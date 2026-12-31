[![progress-banner](https://backend.codecrafters.io/progress/redis/0815acb9-be8a-480c-8c14-32f624518e2e)](https://app.codecrafters.io/users/JellyMoose27?r=2qF)

This is a Redis server implementation completely written in Java. Special thanks to CodeCrafters for creating the challenge!

Current features:
- Response to basic commands such as PING, ECHO, SET, GET, TYPE etc.
- Concurrency support, allowing multiple clients to connect and perform operations on the server.
- List support, allowing for creating lists, adding/removing elements to/from lists and blocking retrieval

Missing features:
- Stream support, currently supports creating Streams but missing Stream IDs features and querying/blocking features.
- Transactions support
- Optimistic locking
- Replication
- RDB Persistence
- AOF Persistence
- Pub/Sub
- Sorted Sets
- Bitmaps
- Geospatial Commands
- Authentication
