package com.ytree.accountmanagement;

import com.ytree.accountmanagement.domain.AccountRepository;
import com.ytree.accountmanagement.domain.ClientRepository;
import com.ytree.accountmanagement.domain.ProviderRepository;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/**
 * An integration test: the whole app over MockMvc, without its third party, the database. No data
 * source is configured, so neither Hibernate nor Flyway starts, and the three repositories are
 * Mockito mocks that a test stubs (autowire them to do so). It needs no Docker. The e2e tests
 * repeat the main flows against a real PostgreSQL.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@SpringBootTest(
    properties =
        "spring.autoconfigure.exclude="
            + "org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration")
@AutoConfigureMockMvc
@MockitoBean(types = {ClientRepository.class, AccountRepository.class, ProviderRepository.class})
public @interface IntegrationTest {}
