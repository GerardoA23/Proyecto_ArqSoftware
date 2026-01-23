import pika
import json
import os
from pymongo import MongoClient
from datetime import datetime
from ..config import MONGO_URI, MONGO_DB_NAME, RABBITMQ_HOST
from ..utils.logger import get_logger

logger = get_logger(__name__)

def extract_metadata(file_path):
    """Extracts metadata from a file."""
    try:
        file_stats = os.stat(file_path)
        metadata = {
            'file_name': os.path.basename(file_path),
            'file_path': file_path,
            'file_size': file_stats.st_size,
            'creation_time': datetime.fromtimestamp(file_stats.st_ctime).isoformat(),
            'modification_time': datetime.fromtimestamp(file_stats.st_mtime).isoformat(),
            'processing_status': 'metadata_extracted',
            'timestamp': datetime.now().isoformat()
        }
        logger.info(f"Extracted metadata for {file_path}")
        return metadata
    except FileNotFoundError:
        logger.error(f"File not found: {file_path}")
        return None

def save_to_mongodb(metadata):
    """Saves metadata to MongoDB."""
    try:
        client = MongoClient(MONGO_URI)
        db = client[MONGO_DB_NAME]
        collection = db['file_metadata']
        collection.insert_one(metadata)
        logger.info(f"Saved metadata for {metadata['file_name']} to MongoDB.")
        client.close()
    except Exception as e:
        logger.error(f"Error saving to MongoDB: {e}")

def callback(ch, method, properties, body):
    """Callback function to process messages from RabbitMQ."""
    message = json.loads(body)
    file_path = message.get('file_path')
    if file_path:
        logger.info(f"Received message to process file: {file_path}")
        metadata = extract_metadata(file_path)
        if metadata:
            save_to_mongodb(metadata)
            # Send message to the next filter (hash generation)
            connection = pika.BlockingConnection(pika.ConnectionParameters(RABBITMQ_HOST))
            channel = connection.channel()
            channel.queue_declare(queue='hash_queue')
            channel.basic_publish(exchange='',
                                  routing_key='hash_queue',
                                  body=json.dumps({'file_path': file_path}))
            connection.close()
            logger.info(f"Sent {file_path} to hash_queue")
    ch.basic_ack(delivery_tag=method.delivery_tag)

def main():
    """Main function to start the metadata extraction filter."""
    connection = pika.BlockingConnection(pika.ConnectionParameters(RABBITMQ_HOST))
    channel = connection.channel()
    channel.queue_declare(queue='metadata_queue')
    channel.basic_consume(queue='metadata_queue', on_message_callback=callback)
    logger.info('Waiting for messages in metadata_queue. To exit press CTRL+C')
    channel.start_consuming()

if __name__ == '__main__':
    main()
