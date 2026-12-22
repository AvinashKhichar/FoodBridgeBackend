package com.foodbridgebackend.repository;

import com.foodbridgebackend.model.PasswordResetToken;
import java.util.List;
import java.util.Optional;
import org.bson.types.ObjectId;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface PasswordResetTokenRepository extends MongoRepository<PasswordResetToken, ObjectId> {
    Optional<PasswordResetToken> findByHashedToken(String hashedToken);
    List<PasswordResetToken> findAllByUserIdAndUsedFalse(ObjectId userId);
}