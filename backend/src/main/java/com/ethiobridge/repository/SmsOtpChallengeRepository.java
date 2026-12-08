package com.ethiobridge.repository;

import com.ethiobridge.entity.SmsOtpChallenge;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface SmsOtpChallengeRepository extends JpaRepository<SmsOtpChallenge, UUID> {
    Optional<SmsOtpChallenge> findTopByPhoneNumberAndPurposeAndConsumedFalseOrderByCreatedAtDesc(String phoneNumber, String purpose);
    Optional<SmsOtpChallenge> findTopByPhoneNumberAndConsumedFalseOrderByCreatedAtDesc(String phoneNumber);
}
