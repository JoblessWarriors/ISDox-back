package com.isdox.back.security;

import org.springframework.test.context.TestContext;
import org.springframework.test.context.support.AbstractTestExecutionListener;

import static com.isdox.back.security.TenantContext.SYSTEM_TENANT_ID;
import static com.isdox.back.security.TenantContext.clearTenant;
import static com.isdox.back.security.TenantContext.setTenantId;

public class TenantTestExecutionListener extends AbstractTestExecutionListener {

    @Override
    public void beforeTestMethod(TestContext testContext) {
        setTenantId(SYSTEM_TENANT_ID);
    }

    @Override
    public void afterTestMethod(TestContext testContext) {
        clearTenant();
    }
}
