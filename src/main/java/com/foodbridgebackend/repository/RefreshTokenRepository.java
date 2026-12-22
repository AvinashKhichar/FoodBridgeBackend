package com.foodbridgebackend.repository;

import com.foodbridgebackend.model.RefreshToken;
import java.util.Optional;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import java.time.Instant;

public interface RefreshTokenRepository extends MongoRepository<RefreshToken, ObjectId> {

    Optional<RefreshToken> findByUserIdAndHashedToken(ObjectId userId, String hashedToken);
    void deleteByUserIdAndHashedToken(ObjectId userId, String hashedToken);


}