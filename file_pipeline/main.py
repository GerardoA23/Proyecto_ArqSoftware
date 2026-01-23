import pika
import json
import argparse
from ..config import RABBITMQ_HOST
from .utils.logger import get_logger

logger = get_logger(__name__)

def send_to_pipeline(file_path):
    """Sends the initial file path to the RabbitMQ pipeline."""
    try:
        connection = pika.BlockingConnection(pika.ConnectionParameters(RABBITMQ_HOST))
        channel = connection.channel()
        channel.queue_declare(queue='metadata_queue')
        channel.basic_publish(exchange='',
                              routing_key='metadata_queue',
                              body=json.dumps({'file_path': file_path}))
        connection.close()
        logger.info(f"Sent {file_path} to the metadata_queue to start processing.")
    except Exception as e:
        logger.error(f"Error sending to RabbitMQ: {e}")

if __name__ == "__main__":
    parser = argparse.ArgumentParser(description='Send a file to the processing pipeline.')
    parser.add_argument('file_path', type=str, help='The absolute path of the file to process.')
    args = parser.parse_args()
    send_to_pipeline(args.file_path)
