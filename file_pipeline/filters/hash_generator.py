import pika
import json
import hashlib
from pymongo import MongoClient
from ..config import MONGO_URI, MONGO_DB_NAME, RABBITMQ_HOST
from ..utils.logger import get_logger

logger = get_logger(__name__)

def generate_hash(file_path):
    """Generates a SHA-256 hash for a file."""
    sha256_hash = hashlib.sha256()
    try:
        with open(file_path, "rb") as f:
            # Read and update hash string value in blocks of 4K
            for byte_block in iter(lambda: f.read(4096), b""):
                sha256_hash.update(byte_block)
        logger.info(f"Generated SHA-256 hash for {file_path}")
        return sha256_hash.hexdigest()
    except FileNotFoundError:
        logger.error(f"File not found: {file_path}")
        return None

def update_mongodb_with_hash(file_path, file_hash):
    """Updates the MongoDB document with the file hash."""
    try:
        client = MongoClient(MONGO_URI)
        db = client[MONGO_DB_NAME]
        collection = db['file_metadata']
        collection.update_one(
            {'file_path': file_path},
            {'$set': {'sha256_hash': file_hash, 'processing_status': 'hash_generated'}}
        )
        logger.info(f"Updated MongoDB with hash for {file_path}")
        client.close()
    except Exception as e:
        logger.error(f"Error updating MongoDB: {e}")

def callback(ch, method, properties, body):
    """Callback function to process messages from RabbitMQ."""
    message = json.loads(body)
    file_path = message.get('file_path')
    if file_path:
        logger.info(f"Received message to hash file: {file_path}")
        file_hash = generate_hash(file_path)
        if file_hash:
            update_mongodb_with_hash(file_path, file_hash)
            # Send message to the next filter (encryption)
            connection = pika.BlockingConnection(pika.ConnectionParameters(RABBITMQ_HOST))
            channel = connection.channel()
            channel.queue_declare(queue='encryption_queue')
            channel.basic_publish(exchange='',
                                  routing_key='encryption_queue',
                                  body=json.dumps({'file_path': file_path}))
            connection.close()
            logger.info(f"Sent {file_path} to encryption_queue")
    ch.basic_ack(delivery_tag=method.delivery_tag)

def main():
    """Main function to start the hash generator filter."""
    connection = pika.BlockingConnection(pika.ConnectionParameters(RABBITMQ_HOST))
    channel = connection.channel()
    channel.queue_declare(queue='hash_queue')
    channel.basic_consume(queue='hash_queue', on_message_callback=callback)
    logger.info('Waiting for messages in hash_queue. To exit press CTRL+C')
    channel.start_consuming()

if __name__ == '__main__':
    main()
