# File Processing Pipeline

This pipeline processes files through a series of filters:

1.  **Metadata Extraction**: Extracts file metadata and stores it in MongoDB.
2.  **Hash Generation**: Generates a SHA-256 hash of the file.
3.  **Encryption**: Encrypts the file using a hybrid RSA and AES scheme.
4.  **Decryption**: Decrypts the file.
5.  **MinIO Upload**: Uploads the original and encrypted files to a MinIO bucket.

The pipeline is orchestrated using RabbitMQ.

## How to Run

1.  **Start the services**:

    ```bash
    docker-compose up -d
    ```

2.  **Create a file to process**:

    ```bash
    echo "This is a test file." > test.txt
    ```

3.  **Send the file to the pipeline**:

    You need to provide the absolute path to the file.

    ```bash
    docker-compose run --rm metadata_extractor python -m file_pipeline.main /app/test.txt
    ```

4.  **Check the logs and data**:

    *   **RabbitMQ**: [http://localhost:15672/](http://localhost:15672/)
    *   **MinIO**: [http://localhost:9001/](http://localhost:9001/)
    *   **MongoDB**: Connect using a client to `mongodb://localhost:27017/` and check the `file_processing` database.
    *   **Logs**: Check the `app.log` file.
