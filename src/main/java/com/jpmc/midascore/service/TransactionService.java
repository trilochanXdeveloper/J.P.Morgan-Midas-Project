package com.jpmc.midascore.service;

import com.jpmc.midascore.dto.Incentive;
import com.jpmc.midascore.entity.TransactionRecord;
import com.jpmc.midascore.entity.UserRecord;
import com.jpmc.midascore.foundation.Transaction;
import com.jpmc.midascore.repository.TransactionRecordRepository;
import com.jpmc.midascore.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.util.Optional;

@Service
public class TransactionService {

    private static final Logger LOG = LoggerFactory.getLogger(TransactionService.class);

    private final UserRepository userRepository;
    private final TransactionRecordRepository transactionRecordRepository;
    private final RestTemplate restTemplate; // 1. Add RestTemplate

    @Value("${incentive.api.url}") // 2. Add Value injector for the URL
    private String INCENTIVE_API_URL;


    public TransactionService(UserRepository userRepository,
                              TransactionRecordRepository transactionRecordRepository,
                              RestTemplate restTemplate) {
        this.userRepository = userRepository;
        this.transactionRecordRepository = transactionRecordRepository;
        this.restTemplate = restTemplate;
    }

    @Transactional(isolation = Isolation.SERIALIZABLE)
    public void process(Transaction transaction) {
        LOG.info("Processing transaction: {}", transaction);

        Optional<UserRecord> senderOpt = userRepository.findById(transaction.getSenderId());
        Optional<UserRecord> recipientOpt = userRepository.findById(transaction.getRecipientId());

        if (senderOpt.isEmpty() || recipientOpt.isEmpty()) {
            LOG.warn("Invalid sender or recipient. Discarding transaction.");
            return;
        }

        UserRecord sender = senderOpt.get();
        UserRecord recipient = recipientOpt.get();

        // Use float for balance math
        float senderBalance = sender.getBalance();
        float transactionAmount = transaction.getAmount();

        if (senderBalance < transactionAmount) {
            LOG.warn("Insufficient funds for sender {}. Skipping transaction.", sender.getName());
            return;
        }

        // --- 4. NEW API CALL LOGIC ---
        float incentiveAmount = 0.0f; // Default incentive
        try {
            // Call the API by POSTing the transaction object
            Incentive incentive = restTemplate.postForObject(INCENTIVE_API_URL, transaction, Incentive.class);
            if (incentive != null) {
                incentiveAmount = incentive.getAmount();
            }
        } catch (Exception e) {
            LOG.error("Failed to fetch incentive from API", e);
        }

        // --- 5. NEW BALANCE LOGIC ---
        // Sender pays ONLY the transaction amount
        sender.setBalance(senderBalance - transactionAmount);

        // Recipient gets transaction amount PLUS incentive
        recipient.setBalance(recipient.getBalance() + transactionAmount + incentiveAmount);

        userRepository.save(sender);
        userRepository.save(recipient);

        // --- 6. UPDATE RECORD ---
        // Save the transaction record WITH the incentive
        TransactionRecord record = new TransactionRecord(sender, recipient, transactionAmount, incentiveAmount);
        transactionRecordRepository.save(record);

        LOG.info("✅ Transaction committed: {} sent {} to {} (Incentive: {})",
                sender.getName(), transaction.getAmount(), recipient.getName(), incentiveAmount);
    }
}