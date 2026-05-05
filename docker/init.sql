DROP DATABASE IF EXISTS tresordb;
CREATE DATABASE tresordb CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE tresordb;

CREATE TABLE `user` (
  `id` int NOT NULL AUTO_INCREMENT,
  `first_name` varchar(30) NOT NULL,
  `last_name` varchar(30) NOT NULL,
  `email` varchar(255) NOT NULL,
  `password` longtext NOT NULL,
  `salt` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `secret` (
  `id` int NOT NULL AUTO_INCREMENT,
  `user_id` int NOT NULL,
  `content` longtext NOT NULL,
  PRIMARY KEY (`id`),
  KEY `user_id` (`user_id`),
  CONSTRAINT `secret_ibfk_1` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- Bestehende Daten (Passwort-Hash + verschlüsselte Secrets)
INSERT INTO `user` VALUES (1,'neo','stutz','neo.stutz@sunrise.net','$2a$12$hPgnYwxQba.6kv1wb/SCOuLl/otwY/UH3ktOFQFSXrlodkziPu/LO','RHXNGiHJ9TL5go63lNJh4Q==');

INSERT INTO `secret` VALUES
(1,1,'o/u3S+HzT7gVTEubWJj16eru0q5LQc8PEuzUFjymS8GilcrREvTPEguq4Mgb1CBuBpHFLAMJWrPZqYa1UkkRvzxrvldYrNDeBm+FOwJA4S85uekU3WYeA7Lam1v2z1PC3VJLplTx4ZieDCwlv/hDEH6/+0e5GrWY+FOUWqLyD1l6knjHO8WxdE9P5QleLWv0iTcdMcA2NZ+5OwI6v1APEA=='),
(2,1,'Y8dmvBQmwtA+tZIZwZO9n1RVen3K5ibN8dEVTVAh48G3jysdGDWv7FJD6+CbyQhHe5MTxiGjLaPUqtruFMoe619Sj0UkDkdVDLLIT65Ea5bLPN8wXv7MBnQ5Rq9rjWWQ'),
(3,1,'4d5b7xDyTbqhfbHk/SOwV8ibzPgMTGsQS+1jes1PJpSbrc3ARGvum09D9SlkznmsDz/dXWgRI44I3uLNNBx2nrfteoRWvZub6wGmaYxnSobG5j2YvZDOp0P5pgWdS/q1ZOjfcRTKmu4SnEAztqmd5OCR0cN6TIR7GZgpK+zHfRQe+TZ/GQZSXkrFY/rLxO16ql3qhlxXRqvBJhkhoRkTUujVh0y2k4QYe3OnrObLBRc=');
