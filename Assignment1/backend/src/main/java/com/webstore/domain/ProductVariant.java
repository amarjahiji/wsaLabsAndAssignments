package com.webstore.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/**
 * One size and color combination a product is sold in, with its own stock.
 * A black M and a red M of the same product are two variants.
 */
@Entity
@Table(name = "product_variants",
        uniqueConstraints = @UniqueConstraint(columnNames = {"product_id", "size_id", "color_id"}))
public class ProductVariant {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "size_id", nullable = false)
    private Size size;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "color_id", nullable = false)
    private Color color;

    // Units of this variant received into stock. Current stock is calculated from orders (see StockService).
    @Column(name = "initial_quantity", nullable = false)
    private Integer initialQuantity;

    protected ProductVariant() {
    }

    public ProductVariant(Product product, Size size, Color color, int initialQuantity) {
        this.product = product;
        this.size = size;
        this.color = color;
        this.initialQuantity = initialQuantity;
    }

    public boolean is(Long sizeId, Long colorId) {
        return size.getId().equals(sizeId) && color.getId().equals(colorId);
    }

    public String label() {
        return size.getName() + " / " + color.getName();
    }

    public Long getId() {
        return id;
    }

    public Product getProduct() {
        return product;
    }

    public Size getSize() {
        return size;
    }

    public Color getColor() {
        return color;
    }

    public Integer getInitialQuantity() {
        return initialQuantity;
    }

    public void setInitialQuantity(Integer initialQuantity) {
        this.initialQuantity = initialQuantity;
    }
}
