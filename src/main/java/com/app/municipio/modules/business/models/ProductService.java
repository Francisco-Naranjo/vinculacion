package com.app.municipio.modules.business.models;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Entity
@Table(name = "product_service")
@Data
@NoArgsConstructor
@Builder
@AllArgsConstructor
public class ProductService {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "product_service_id")
    private Integer id;

    @ManyToOne
    @JoinColumn(name = "business_id", nullable = false)
    private Business business;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "reference_price", nullable = false)
    private BigDecimal price;

    @Column(name = "photo_url")
    private String photoUrl;

}
