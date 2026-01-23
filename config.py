import os

# RabbitMQ Configuration
RABBITMQ_HOST = os.getenv('RABBITT_HOST', 'localhost')
RABBITMQ_PORT = os.getenv('RABBIT_PORT', 5672)
RABBITMQ_USER = os.getenv('RABBIT_USER', 'guest')
RABBITMQ_PASS = os.getenv('RABBIT_PASS', 'guest')

# MongoDB Configuration
MONGO_URI = os.getenv('MONGO_URI', 'mongodb://localhost:27017/')
MONGO_DB_NAME = os.getenv('MONGO_DB', 'file_processing')

# MinIO Configuration
MINIO_HOST = os.getenv('MINIO_HOST', 'localhost:9000')
MINIO_ACCESS_KEY = os.getenv('MINIO_ACCESS_KEY', 'minioadmin')
MINIO_SECRET_KEY = os.getenv('MINIO_SECRET_KEY', 'minioadmin')
MINIO_BUCKET_NAME = os.getenv('MINIO_BUCKET', 'file-bucket')

# Logging Configuration
LOG_FILE_PATH = 'app.log'

# File paths
DOWNLOAD_PATH = 'downloads'
