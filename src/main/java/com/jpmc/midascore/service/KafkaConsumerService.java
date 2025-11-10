package com.jpmc.midascore.service;

import com.jpmc.midascore.entity.TransactionRecord;
import com.jpmc.midascore.entity.UserRecord;
import com.jpmc.midascore.foundation.Transaction;
import com.jpmc.midascore.repository.TransactionRecordRepository;
import com.jpmc.midascore.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;
import java.util.Optional;

@Service
public class KafkaConsumerService {

    private static final Logger LOG = LoggerFactory.getLogger(KafkaConsumerService.class);

    // Inject both repositories
    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TransactionRecordRepository transactionRecordRepository;

    // This part is the same, but the logic inside is new
    @KafkaListener(topics = "${general.kafka-topic}", groupId = "${spring.kafka.consumer.group-id}")
    public void consume(Transaction transaction) {
        LOG.info("Consumed message: {}", transaction);

        try {
            // Validation 1 & 2: Check if sender and recipient are valid
            Optional<UserRecord> senderOpt = userRepository.findById(transaction.getSenderId());
            Optional<UserRecord> recipientOpt = userRepository.findById(transaction.getRecipientId());

            if (senderOpt.isEmpty() || recipientOpt.isEmpty()) {
                LOG.warn("Transaction failed: Invalid sender or recipient ID. Discarding.");
                return; // Discard transaction
            }

            UserRecord sender = senderOpt.get();
            UserRecord recipient = recipientOpt.get();

            // Validation 3: Check if sender has enough balance
            if (sender.getBalance() >= transaction.getAmount()) {
                // All conditions met! Process the transaction.

                // Adjust balances
                sender.setBalance(sender.getBalance() - transaction.getAmount());
                recipient.setBalance(recipient.getBalance() + transaction.getAmount());

                // Save the updated balances
                userRepository.save(sender);
                userRepository.save(recipient);

                // Record the transaction
                TransactionRecord record = new TransactionRecord(sender, recipient, transaction.getAmount());
                transactionRecordRepository.save(record);

                LOG.info("Successfully processed transaction.");
            } else {
                // Not enough funds, discard.
                LOG.warn("Transaction failed: Insufficient funds. Discarding.");
            }

        } catch (Exception e) {
            LOG.error("Error processing transaction", e);
        }
    }
}