package com.stream.stream.security.policy;

import com.stream.stream.security.policy.SecOps.Operation;
import com.stream.stream.error.exception.SecOpsViolationException;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.aop.support.AopUtils;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;

@Aspect
@Component
public class SecOpsAspect {

    @Around("@within(com.stream.stream.security.policy.SecOps)")
    public Object enforceClassOperation(ProceedingJoinPoint joinPoint) throws Throwable {
        Class<?> targetClass = AopUtils.getTargetClass(joinPoint.getTarget());
        SecOps classPolicy = AnnotatedElementUtils.findMergedAnnotation(
                targetClass, SecOps.class);
        if (classPolicy == null) {
            return joinPoint.proceed();
        }

        Method method = AopUtils.getMostSpecificMethod(
                ((org.aspectj.lang.reflect.MethodSignature) joinPoint.getSignature()).getMethod(),
                targetClass);
        SecOps methodOperation = AnnotatedElementUtils.findMergedAnnotation(method, SecOps.class);
        Operation requestedOperation = methodOperation == null
                ? classPolicy.value()
                : methodOperation.value();

        if (requestedOperation != classPolicy.value()) {
            throw new SecOpsViolationException(
                    requestedOperation + " operation is not allowed by the class policy "
                            + classPolicy.value());
        }

        return joinPoint.proceed();
    }
}
