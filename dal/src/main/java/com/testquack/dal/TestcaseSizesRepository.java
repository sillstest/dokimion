package com.testquack.dal;

import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;
import com.testquack.beans.TestcaseSizes;

public interface TestcaseSizesRepository extends TestcaseSizesRepositoryCustom,
        PagingAndSortingRepository<TestcaseSizes, String>, CrudRepository<TestcaseSizes, String>, CommonRepository<TestcaseSizes> {
}
