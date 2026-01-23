import pika
import json
from pymongo import MongoClient
from Crypto.PublicKey import RSA
from Crypto.Cipher import AES, PKCS1_OAEP
from ..config import MONGO_URI, MONGO_DB_NAME, RABBITMQ_HOST
from ..utils.logger import get_logger

logger = get_logger(__name__)

def decrypt_file(encrypted_file_path):
    """Decrypts a file using RSA and AES."""
    try:
        with open(encrypted_file_path, 'rb') as f_in:
            private_key = RSA.import_key(open('../private.pem').read())

            enc_session_key, nonce, tag, ciphertext = \
                [ f_in.read(x) for x in (private_key.size_in_bytes(), 16, 16, -1) ]

            # Decrypt the session key with the private RSA key
            cipher_rsa = PKCS1_OAEP.new(private_key)
            session_key = cipher_rsa.decrypt(enc_session_key)

            # Decrypt the data with the AES session key
            cipher_aes = AES.new(session_key, AES.MODE_EAX, nonce)
            data = cipher_aes.decrypt_and_verify(ciphertext, tag)

            decrypted_file_path = encrypted_file_path.replace('.enc', '.dec')
            with open(decrypted_file_path, 'wb') as f_out:
                f_out.write(data)
            logger.info(f"Decrypted {encrypted_file_path} to {decrypted_file_path}")
            return decrypted_file_path
    except FileNotFoundError:
        logger.error(f"File not found: {encrypted_file_path}")
        return None

def update_mongodb_with_decryption_status(encrypted_file_path):
    """Updates the MongoDB document with the decryption status."""
    original_file_path = encrypted_file_path.replace('.enc', '')
    try:
        client = MongoClient(MONGO_URI)
        db = client[MONGO_DB_NAME]
        collection = db['file_metadata']
        collection.update_one(
            {'file_path': original_file_path},
            {'$set': {'processing_status': 'decrypted'}}
        )
        logger.info(f"Updated MongoDB with decryption status for {original_file_path}")
        client.close()
    except Exception as e:
        logger.error(f"Error updating MongoDB: {e}")

def callback(ch, method, properties, body):
    """Callback function to process messages from RabbitMQ."""
    message = json.loads(body)
    encrypted_file_path = message.get('file_path')
    if encrypted_file_path:
        logger.info(f"Received message to decrypt file: {encrypted_file_path}")
        decrypted_file_path = decrypt_file(encrypted_file_path)
        if decrypted_file_path:
            update_mongodb_with_decryption_status(encrypted_file_path)
            original_file_path = encrypted_file_path.replace('.enc', '')
            # Send message to the next filter (MinIO upload)
            connection = pika.BlockingConnection(pika.ConnectionParameters(RABBITMQ_HOST))
            channel = connection.channel()
            channel.queue_declare(queue='minio_upload_queue')
            channel.basic_publish(exchange='',
                                  routing_key='minio_upload_queue',
                                  body=json.dumps({'original_file_path': original_file_path, 'encrypted_file_path': encrypted_file_path}))
            connection.close()
            logger.info(f"Sent {original_file_path} and {encrypted_file_path} to minio_upload_queue")
    ch.basic_ack(delivery_tag=method.delivery_tag)

def main():
    """Main function to start the decryption filter."""
    connection = pika.BlockingConnection(pika.ConnectionParameters(RABBITMQ_HOST))
    channel = connection.channel()
    channel.queue_declare(queue='decryption_queue')
    channel.basic_consume(queue='decryption_queue', on_message_callback=callback)
    logger.info('Waiting for messages in decryption_queue. To exit press CTRL+C')
    channel.start_consuming()

if __name__ == '__main__':
    main()
