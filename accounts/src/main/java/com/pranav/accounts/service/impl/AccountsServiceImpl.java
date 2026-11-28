package com.pranav.accounts.service.impl;

import com.pranav.accounts.constants.AccountsConstants;
import com.pranav.accounts.dto.AccountsDto;
import com.pranav.accounts.dto.CustomerDto;
import com.pranav.accounts.entity.Accounts;
import com.pranav.accounts.entity.Customer;
import com.pranav.accounts.exception.CustomerAlreadyExistsException;
import com.pranav.accounts.exception.ResourceNotFoundException;
import com.pranav.accounts.mapper.AccountsMapper;
import com.pranav.accounts.mapper.CustomerMapper;
import com.pranav.accounts.repository.AccountsRepository;
import com.pranav.accounts.repository.CustomerRepository;
import com.pranav.accounts.service.IAccountsService;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;

@Service
@AllArgsConstructor
public class AccountsServiceImpl implements IAccountsService {

    private AccountsRepository accountsRepository;
    private CustomerRepository customerRepository;

    @Override
    public void createAccount(CustomerDto customerDto) {
        Customer customer = CustomerMapper.mapToCustomer(customerDto, new Customer());
        Optional<Customer> optionalCustomer = customerRepository.findByMobileNumber(customerDto.getMobileNumber());
        if (optionalCustomer.isPresent()) {
            throw new CustomerAlreadyExistsException("Customer already registered with given mobileNumber "
                    + customerDto.getMobileNumber());
        }
        customer.setCreatedAt(LocalDate.now());
        customer.setCreatedBy("Anonymous");
        Customer savedCustomer = customerRepository.save(customer);
        accountsRepository.save(createNewAccount(savedCustomer));
    }

    @Override
    public CustomerDto fetchAccount(String mobileNumber) {
        Customer customer = customerRepository.findByMobileNumber(mobileNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Customer", "mobileNumber", mobileNumber));
        Accounts accounts = accountsRepository.findByCustomerId(customer.getCustomerId())
                .orElseThrow(() -> new ResourceNotFoundException("Account", "customerId",
                        customer.getCustomerId().toString()));
        CustomerDto customerDto = CustomerMapper.mapToCustomerDto(customer, new CustomerDto());
        customerDto.setAccountsDto(AccountsMapper.mapToAccountsDto(accounts, new AccountsDto()));
        return customerDto;
    }

    @Override
    @Transactional
    public boolean updateAccount(CustomerDto customerDto) {
        AccountsDto accountsDto = customerDto.getAccountsDto();
        if (accountsDto == null) {
            return false;
        }
        Accounts accounts = accountsRepository.findById(accountsDto.getAccountNumber())
                .orElseThrow(() -> new ResourceNotFoundException("Account", "accountNumber",
                        accountsDto.getAccountNumber().toString()));
        Long customerId = accounts.getCustomerId();
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer", "customerId",
                        customerId.toString()));

        // the new mobile number must not belong to a different customer
        customerRepository.findByMobileNumber(customerDto.getMobileNumber())
                .filter(existing -> !existing.getCustomerId().equals(customerId))
                .ifPresent(existing -> {
                    throw new CustomerAlreadyExistsException("Customer already registered with given mobileNumber "
                            + customerDto.getMobileNumber());
                });

        AccountsMapper.mapToAccounts(accountsDto, accounts);
        accounts.setUpdatedAt(LocalDate.now());
        accounts.setUpdatedBy("Anonymous");
        accountsRepository.save(accounts);

        CustomerMapper.mapToCustomer(customerDto, customer);
        customer.setUpdatedAt(LocalDate.now());
        customer.setUpdatedBy("Anonymous");
        customerRepository.save(customer);
        return true;
    }

    @Override
    @Transactional
    public boolean deleteAccount(String mobileNumber) {
        Customer customer = customerRepository.findByMobileNumber(mobileNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Customer", "mobileNumber", mobileNumber));
        accountsRepository.deleteByCustomerId(customer.getCustomerId());
        customerRepository.deleteById(customer.getCustomerId());
        return true;
    }

    private Accounts createNewAccount(Customer customer) {
        Accounts newAccount = new Accounts();
        newAccount.setCustomerId(customer.getCustomerId());
        // 10 digits, and below the int limit of the account_number column
        long randomAccountNumber = ThreadLocalRandom.current().nextLong(1_000_000_000L, 1_900_000_000L);
        newAccount.setAccountNumber(randomAccountNumber);
        newAccount.setAccountType(AccountsConstants.SAVINGS);
        newAccount.setBranchAddress(AccountsConstants.ADDRESS);
        newAccount.setCreatedAt(LocalDate.now());
        newAccount.setCreatedBy("Anonymous");
        return newAccount;
    }
}
