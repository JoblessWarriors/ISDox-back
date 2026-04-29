package com.isdox.back.security.tenant;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.function.Supplier;

@Service
public class SystemTenantExecutionService {

    @Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
    public <T> T executeAsRootReadOnly(Supplier<T> operation) {
        return operation.get();
    }
}
