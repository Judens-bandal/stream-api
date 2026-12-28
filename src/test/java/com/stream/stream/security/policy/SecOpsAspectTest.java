package com.stream.stream.security.policy;

import com.stream.stream.error.exception.SecOpsViolationException;
import org.junit.jupiter.api.Test;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SecOpsAspectTest {
    @Test
    void enforcesClassPolicyAfterPackageMove() {
        AspectJProxyFactory factory = new AspectJProxyFactory(new ReadOnlyService());
        factory.addAspect(new SecOpsAspect());
        ReadOnlyService service = factory.getProxy();

        assertThat(service.read()).isEqualTo("ok");
        assertThatThrownBy(service::write).isInstanceOf(SecOpsViolationException.class);
    }

    @SecOps(SecOps.Operation.READ)
    static class ReadOnlyService {
        public String read() {
            return "ok";
        }

        @SecOps(SecOps.Operation.WRITE)
        public void write() {
        }
    }
}
