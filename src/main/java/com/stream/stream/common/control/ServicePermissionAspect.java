package com.stream.stream.common.control;

import jakarta.servlet.http.HttpServletRequest;
import java.lang.reflect.Method;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.aop.support.AopUtils;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Aspect
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
@RequiredArgsConstructor
public class ServicePermissionAspect {
    private final ServiceAccessGuard accessGuard;

    @Around("execution(public * *(..)) && ("
            + "@within(com.stream.stream.common.control.ServicePermissions) || "
            + "@annotation(com.stream.stream.common.control.ServicePermissions) || "
            + "@annotation(com.stream.stream.common.control.RequirePermission))")
    public Object authorize(ProceedingJoinPoint joinPoint) throws Throwable {
        Class<?> targetClass = AopUtils.getTargetClass(joinPoint.getTarget());
        Method method = AopUtils.getMostSpecificMethod(
                ((MethodSignature) joinPoint.getSignature()).getMethod(), targetClass);
        ServicePermissions service = AnnotatedElementUtils.findMergedAnnotation(method, ServicePermissions.class);
        if (service == null) {
            service = AnnotatedElementUtils.findMergedAnnotation(targetClass, ServicePermissions.class);
        }
        RequirePermission required = AnnotatedElementUtils.findMergedAnnotation(method, RequirePermission.class);
        if (service == null || required == null) {
            throw new IllegalStateException("Missing service or permission declaration on "
                    + targetClass.getSimpleName() + "." + method.getName());
        }
        accessGuard.require(resolveRequest(joinPoint.getArgs()), null, service.value(), required.value());
        return joinPoint.proceed();
    }

    private HttpServletRequest resolveRequest(Object[] arguments) {
        for (Object argument : arguments) {
            if (argument instanceof HttpServletRequest request) {
                return request;
            }
        }
        return RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes
                ? attributes.getRequest() : null;
    }
}
