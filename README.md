[![progress-banner](https://backend.codecrafters.io/progress/redis/0815acb9-be8a-480c-8c14-32f624518e2e)](https://app.codecrafters.io/users/JellyMoose27?r=2qF)

# Redis Server Implementation in Java

A Redis-compatible server implemented entirely in Java as part of the [CodeCrafters Redis challenge](https://codecrafters.io/).

The project aims to recreate core Redis functionality while exploring network programming, concurrency, data structures, and client-server communication.

## Implemented Features

### Core Commands
- `PING` and `ECHO`
- `SET` and `GET`, including key expiration
- `TYPE`

### List Operations
- `LPUSH` and `RPUSH`
- `LPOP` and `BLPOP`
- List length and range queries using `LLEN` and `LRANGE`

### Stream Operations
- Basic stream creation using `XADD`
- Stream entry and field-value storage

### Networking and Concurrency
- TCP-based client-server communication
- Support for multiple simultaneous client connections
- Concurrent command execution
- RESP (Redis Serialization Protocol) parsing and response handling

## Planned Features

The following Redis features have not yet been implemented:

- Complete stream functionality, including stream ID validation, querying, and blocking operations
- Transactions
- Optimistic locking
- Replication
- RDB persistence
- AOF persistence
- Pub/Sub
- Sorted Sets
- Bitmaps
- Geospatial commands
- Authentication

## Technologies

- Java
- TCP Sockets
- Java Concurrency Utilities
- Redis Serialization Protocol (RESP)

## Acknowledgements

Special thanks to [CodeCrafters](https://codecrafters.io/) for providing the challenge and learning resources that made this project possible.
