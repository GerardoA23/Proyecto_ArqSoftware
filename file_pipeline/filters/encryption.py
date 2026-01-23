import pika
import json
import os
from pymongo import MongoClient
from Crypto.PublicKey import RSA
from Crypto.Cipher import AES, PKCS1_OAEP
from ..config import MONGO_URI, MONGO_DB_NAME, RABBITMQ_HOST
from ..utils.logger import get_logger

logger = get_logger(__name__)

def encrypt_file(file_path):
    """Encrypts a file using RSA and AES."""
    try:
        with open(file_path, 'rb') as f_in:
            # Generate a random session key
            session_key = os.urandom(16)

            # Encrypt the session key with the public RSA key
            public_key = RSA.import_key(open('../public.pem').read())
            cipher_rsa = PKCS1_OAEP.new(public_key)
            enc_session_key = cipher_rsa.encrypt(session_key)

            # Encrypt the data with the AES session key
            cipher_aes = AES.new(session_key, AES.MODE_EAX)
            ciphertext, tag = cipher_aes.encrypt_and_digest(f_in.read())

            encrypted_file_path = file_path + '.enc'
            with open(encrypted_file_path, 'wb') as f_out:
                [f_out.write(x) for x in (enc_session_key, cipher_aes.nonce, tag, ciphertext)]
            logger.info(f"Encrypted {file_path} to {encrypted_file_path}")
            return encrypted_file_path
    except FileNotFoundError:
        logger.error(f"File not found: {file_path}")
        return None

def update_mongodb_with_encryption_status(file_path, encrypted_file_path):
    """Updates the MongoDB document with the encryption status."""
    try:
        client = MongoClient(MONGO_URI)
        db = client[MONGO_DB_NAME]
        collection = db['file_metadata']
        collection.update_one(
            {'file_path': file_path},
            {'$set': {'encrypted_file_path': encrypted_file_path, 'processing_status': 'encrypted'}}
        )
        logger.info(f"Updated MongoDB with encryption status for {file_path}")
        client.close()
    except Exception as e:
        logger.error(f"Error updating MongoDB: {e}")

def callback(ch, method, properties, body):
    """Callback function to process messages from RabbitMQ."""
    message = json.loads(body)
    file_path = message.get('file_path')
    if file_path:
        logger.info(f"Received message to encrypt file: {file_path}")
        encrypted_file_path = encrypt_file(file_path)
        if encrypted_file_path:
            update_mongodb_with_encryption_status(file_path, encrypted_file_path)
            # Send message to the next filter (decryption)
            connection = pika.BlockingConnection(pika.ConnectionParameters(RABBITMQ_HOST))
            channel = connection.channel()
            channel.queue_declare(queue='decryption_queue')
            channel.basic_publish(exchange='',
                                  routing_key='decryption_queue',
                                  body=json.dumps({'file_path': encrypted_file_path}))
            connection.close()
            logger.info(f"Sent {encrypted_file_path} to decryption_queue")
    ch.basic_ack(delivery_tag=method.delivery_tag)

def main():
    """Main function to start the encryption filter."""
    connection = pika.BlockingConnection(pika.ConnectionParameters(RABBITMQ_HOST))
    channel = connection.channel()
    channel.queue_declare(queue='encryption_queue')
    channel.basic_consume(queue='encryption_queue', on_message_callback=callback)
    logger.info('Waiting for messages in encryption_queue. To exit press CTRL+C')
    channel.start_consuming()

if __name__ == '__main__':
    main()
