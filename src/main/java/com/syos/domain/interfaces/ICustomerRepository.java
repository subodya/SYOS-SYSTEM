package com.syos.domain.interfaces;

import com.syos.domain.entities.Customer;
import java.util.Optional;

public interface ICustomerRepository {
    int save(Customer customer);
    Optional<Customer> findByUsername(String username);
    Optional<Customer> findById(int customerId);
}