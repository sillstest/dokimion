package com.testquack.dal;

import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;
import com.testquack.beans.TestCase;

public interface TestCaseRepository extends TestCaseRepositoryCustom,
        PagingAndSortingRepository<TestCase, String>, CrudRepository<TestCase, String>, CommonRepository<TestCase> {
}
