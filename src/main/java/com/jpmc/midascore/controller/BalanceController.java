package com.jpmc.midascore.controller;

import com.jpmc.midascore.entity.UserRecord;
import com.jpmc.midascore.foundation.Balance;
import com.jpmc.midascore.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.swing.plaf.basic.BasicLabelUI;
import java.util.Optional;

@RestController
public class BalanceController {

    private final UserRepository userRepository;

    @Autowired
    public BalanceController(UserRepository userRepository){
        this.userRepository = userRepository;
    }

    @GetMapping("/balance")
    public Balance getBalance(@RequestParam("userId") Long userId){

        // Create a new, empty balance object
        Balance balance = new Balance();

        // Find the user in the database by their ID
        Optional<UserRecord> userRecord = userRepository.findById(userId);

        if (userRecord.isPresent()) {
            // --- User was found ---
            // Get the user's balance and set it in the response object
            balance.setAmount(userRecord.get().getBalance());
        }
        else {
            // --- User was not found ---
            // Per the instructions, return a balance of 0.
            balance.setAmount(0.0f);
        }
      return balance; // Spring automatically converts this to JSON
    }
}
