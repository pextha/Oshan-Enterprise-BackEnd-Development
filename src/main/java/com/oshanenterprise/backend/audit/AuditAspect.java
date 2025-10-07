package com.oshanenterprise.backend.audit;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.oshanenterprise.backend.entity.Audit.AuditEntity;
import com.oshanenterprise.backend.entity.Auth.User;
import com.oshanenterprise.backend.repository.Audit.AuditRepository;
import com.oshanenterprise.backend.repository.Auth.UserRepository;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import java.lang.reflect.Field;
import java.lang.reflect.ParameterizedType;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Aspect
@Component
@RequiredArgsConstructor
public class AuditAspect {

    private final AuditRepository auditRepository;
    private final ObjectMapper objectMapper;
    private final UserRepository userRepository;
    private final EntityManager entityManager;

    private String serializeSimpleFields(Object entity) {
        try {
            Map<String, Object> simpleFields = new HashMap<>();
            for (Field field : entity.getClass().getDeclaredFields()) {
                field.setAccessible(true);
                Object value = field.get(entity);
                if (value == null ||
                        value instanceof String ||
                        value instanceof Number ||
                        value instanceof Boolean ||
                        value instanceof java.util.Date ||
                        value instanceof java.time.temporal.Temporal) {
                    simpleFields.put(field.getName(), value);
                }
            }
            return objectMapper.writeValueAsString(simpleFields);
        } catch (Exception e) {
            System.out.println("Failed to serialize entity fields: " + e.getMessage());
            return null;
        }
    }

    @Around("execution(* com.oshanenterprise.backend..*.save(..)) || execution(* com.oshanenterprise.backend..*.delete*(..))")
    public Object auditServiceMethods(org.aspectj.lang.ProceedingJoinPoint joinPoint) throws Throwable {
        Object[] args = joinPoint.getArgs();
        String methodName = joinPoint.getSignature().getName();
        String targetClassName = joinPoint.getTarget().getClass().getName();
        String fullMethodName = targetClassName + "." + methodName;

        System.out.println("Intercepted method: " + fullMethodName + ", args: " + args.length);

        Class<?> entityClass = null;
        Object entity = null;
        Long entityId = null;

        if (args.length > 0 && args[0] != null) {
            Object firstArg = args[0];
            if (methodName.startsWith("delete") && (firstArg instanceof Long || firstArg instanceof Integer)) {
                entityId = firstArg instanceof Long ? (Long) firstArg : ((Integer) firstArg).longValue();
                entityClass = getEntityClassFromTarget(joinPoint.getTarget());
                if (entityClass != null && entityClass.isAnnotationPresent(Audit.class)) {
                    entity = entityManager.find(entityClass, entityId);
                }
            } else if (firstArg.getClass().isAnnotationPresent(Audit.class)) {
                entity = firstArg;
                entityClass = firstArg.getClass();
                entityId = getEntityId(entity);
            }
        }

        if (entityClass == null || !entityClass.isAnnotationPresent(Audit.class)) {
            System.out.println("Skipping audit for method: " + fullMethodName + ", no @Audit annotation or entity class not found");
            return joinPoint.proceed();
        }

        Audit auditAnnotation = entityClass.getAnnotation(Audit.class);
        String modelName = auditAnnotation.modelName();
        String action = methodName.contains("save") ? (entityId == null ? "CREATE" : "UPDATE") : "DELETE";

        System.out.println("Auditing action: " + action + ", model: " + modelName + ", entityId: " + entityId);

        String oldData = null;
        if (entityId != null && (action.equals("UPDATE") || action.equals("DELETE"))) {
            Object oldEntity = entityManager.find(entityClass, entityId);
            oldData = oldEntity != null ? serializeSimpleFields(oldEntity) : null;
            System.out.println("Old data for " + modelName + " ID " + entityId + ": " + oldData);
        }

        Object result = joinPoint.proceed();

        String newData = null;
        if (action.equals("CREATE") || action.equals("UPDATE")) {
            newData = serializeSimpleFields(entity != null ? entity : result);
            System.out.println("New data for " + modelName + ": " + newData);
        }

        User performedBy = getCurrentUserId();

        AuditEntity auditEntity = new AuditEntity();
        auditEntity.setModelName(modelName);
        auditEntity.setModelId(entityId != null ? entityId : getEntityId(result));
        auditEntity.setAction(action);
        auditEntity.setOldData(oldData);
        auditEntity.setNewData(newData);
        auditEntity.setPerformedBy(performedBy);
        auditEntity.setPerformedAt(LocalDateTime.now());

        System.out.println("Saving audit record for " + modelName + ", action: " + action + ", modelId: " + auditEntity.getModelId() + ", performedBy: " + performedBy);
        auditRepository.save(auditEntity);

        return result;
    }

    private Class<?> getEntityClassFromTarget(Object target) {
        Class<?> targetClass = target.getClass();
        while (targetClass != null && !targetClass.equals(Object.class)) {
            if (targetClass.getGenericInterfaces().length > 0) {
                for (java.lang.reflect.Type genericInterface : targetClass.getGenericInterfaces()) {
                    if (genericInterface instanceof ParameterizedType) {
                        ParameterizedType parameterizedType = (ParameterizedType) genericInterface;
                        if (parameterizedType.getRawType().getTypeName().contains("org.springframework.data.repository")) {
                            Class<?> entityClass = (Class<?>) parameterizedType.getActualTypeArguments()[0];
                            if (entityClass.isAnnotationPresent(Audit.class)) {
                                return entityClass;
                            }
                        }
                    }
                }
            }
            targetClass = targetClass.getSuperclass();
        }

        String className = target.getClass().getSimpleName();
        if (className.endsWith("Repository") || className.endsWith("RepositoryImpl")) {
            String entityName = className.replace("RepositoryImpl", "").replace("Repository", "");
            try {
                String packageName = target.getClass().getPackageName().replace("repository", "entity");
                return Class.forName(packageName + "." + entityName);
            } catch (ClassNotFoundException e) {
                System.out.println("Failed to infer entity class from repository: " + className);
            }
        } else if (className.endsWith("ServiceImpl")) {
            String entityName = className.replace("ServiceImpl", "");
            try {
                String packageName = target.getClass().getPackageName().replace("service", "entity");
                return Class.forName(packageName + "." + entityName);
            } catch (ClassNotFoundException e) {
                System.out.println("Failed to infer entity class from service: " + className);
            }
        }

        return null;
    }

    private Long getEntityId(Object entity) {
        if (entity == null) {
            return null;
        }
        try {
            Field field = entity.getClass().getDeclaredField("id");
            field.setAccessible(true);
            Object value = field.get(entity);
            if (value instanceof Integer) {
                return ((Integer) value).longValue();
            } else if (value instanceof Long) {
                return (Long) value;
            }
            return null;
        } catch (NoSuchFieldException | IllegalAccessException e) {
            System.out.println("Failed to get entity ID: " + e.getMessage());
            return null;
        }
    }

    private User getCurrentUserId() {
        try {
            Object principal = SecurityContextHolder.getContext().getAuthentication().getPrincipal();
            if (principal instanceof UserDetails) {
                String username = ((UserDetails) principal).getUsername();
                Optional<User> user = userRepository.findByEmail(username);
                if (user.isPresent()) {
                    return user.get();
                } else {
                    // Fallback: use username directly
                    return user.get();
                }
            }
        } catch (Exception e) {
            System.out.println("Failed to get user ID or Email: " + e.getMessage());
        }
        return null;
    }
}
