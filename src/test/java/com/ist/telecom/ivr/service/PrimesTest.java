package com.ist.telecom.ivr.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PrimesTest {

    @Test
    void belowTwoIsNotPrime() {
        assertFalse(Primes.isPrime(0));
        assertFalse(Primes.isPrime(1));
        assertFalse(Primes.isPrime(-7));
    }

    @Test
    void smallPrimes() {
        assertTrue(Primes.isPrime(2));
        assertTrue(Primes.isPrime(3));
        assertTrue(Primes.isPrime(5));
        assertTrue(Primes.isPrime(7));
        assertTrue(Primes.isPrime(11));
        assertTrue(Primes.isPrime(13));
    }

    @Test
    void compositesAreNotPrime() {
        assertFalse(Primes.isPrime(4));
        assertFalse(Primes.isPrime(6));
        assertFalse(Primes.isPrime(8));
        assertFalse(Primes.isPrime(9));
        assertFalse(Primes.isPrime(10));
        assertFalse(Primes.isPrime(12));
    }

    @Test
    void seedNumberSums() {
        // These are the digit sums produced by the test identities in db.md §5.
        assertTrue(Primes.isPrime(5));   // +201001000001
        assertFalse(Primes.isPrime(6));  // +201001000002
        assertTrue(Primes.isPrime(7));   // +201001000003
        assertFalse(Primes.isPrime(8));  // +201001000004
    }

    @Test
    void largePrime() {
        assertTrue(Primes.isPrime(997));
        assertFalse(Primes.isPrime(1000));
    }
}
