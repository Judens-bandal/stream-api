package com.stream.stream.entity;

import com.stream.stream.common.control.Permission;
import com.stream.stream.common.control.ServicePermissionWRDU;
import jakarta.persistence.*;
import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "role_service_permission", uniqueConstraints = @UniqueConstraint(
        name = "uk_role_service_permission", columnNames = {"role_name", "service_name", "permission"}))
public class RoleServicePermissionEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "role_name", nullable = false, length = 32)
    private String roleName;

    @Enumerated(EnumType.STRING)
    @Column(name = "service_name", nullable = false, length = 64)
    private ServicePermissionWRDU serviceName;

    @Enumerated(EnumType.STRING)
    @Column(name = "permission", nullable = false, length = 8)
    private Permission permission;
}
