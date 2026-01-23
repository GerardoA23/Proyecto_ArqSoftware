import pika
import json
import os
from minio import Minio
from pymongo import MongoClient
from ..config import MONGO_URI, MONGO_DB_NAME, RABBITMQ_HOST, MINIO_HOST, MINIO_ACCESS_KEY, MINIO_SECRET_KEY, MINIO_BUCKET_NAME
from ..utils.logger import get_logger

logger = get_logger(__name__)

def upload_to_minio(file_path, object_name):
    """Uploads a file to MinIO."""
    try:
        client = Minio(MINIO_HOST, access_key=MINIO_ACCESS_KEY, secret_key=MINIO_SECRET_KEY, secure=False)
        # Make bucket if not exist
        found = client.bucket_exists(MINIO_BUCKET_NAME)
        if not found:
            client.make_bucket(MINIO_BUCKET_NAME)
            logger.info(f"Created bucket {MINIO_BUCKET_NAME}")
        else:
            logger.info(f"Bucket {MINIO_BUCKET_NAME} already exists")

        client.fput_object(MINIO_BUCKET_NAME, object_name, file_path)
        logger.info(f"'{file_path}' is successfully uploaded as object '{object_name}' to bucket '{MINIO_BUCKET_NAME}'.")
        return object_name
    except Exception as e:
        logger.error(f"Error uploading to MinIO: {e}")
        return None

def update_mongodb_with_minio_links(original_file_path, original_object_name, encrypted_object_name):
    """Updates the MongoDB document with MinIO object names."""
    try:
        client = MongoClient(MONGO_URI)
        db = client[MONGO_DB_NAME]
        collection = db['file_metadata']
        collection.update_one(
            {'file_path': original_file_path},
            {'$set': {
                'minio_original_object': original_object_name,
                'minio_encrypted_object': encrypted_object_name,
                'processing_status': 'completed'
            }}
        )
        logger.info(f"Updated MongoDB with MinIO links for {original_file_path}")
        client.close()
    except Exception as e:
        logger.error(f"Error updating MongoDB: {e}")

def callback(ch, method, properties, body):
    """Callback function to process messages from RabbitMQ."""
    message = json.loads(body)
    original_file_path = message.get('original_file_path')
    encrypted_file_path = message.get('encrypted_file_path')

    if original_file_path and encrypted_file_path:
        logger.info(f"Received message to upload files: {original_file_path}, {encrypted_file_path}")

        original_object_name = os.path.basename(original_file_path)
        encrypted_object_name = os.path.basename(encrypted_file_path)

        original_upload = upload_to_minio(original_file_path, original_object_name)
        encrypted_upload = upload_to_minio(encrypted_file_path, encrypted_object_name)

        if original_upload and encrypted_upload:
            update_mongodb_with_minio_links(original_file_path, original_object_name, encrypted_object_name)

    ch.basic_ack(delivery_tag=method.delivery_tag)

def main():
    """Main function to start the MinIO uploader filter."""
    connection = pika.BlockingConnection(pika.ConnectionParameters(RABBITMQ_HOST))
    channel = connection.channel()
    channel.queue_declare(queue='minio_upload_queue')
    channel.basic_consume(queue='minio_upload_queue', on_message_callback=callback)
    logger.info('Waiting for messages in minio_upload_queue. To exit press CTRL+C')
    channel.start_consuming()

if __name__ == '__main__':
    main()
