package com.slick.social_spark.model;

import jakarta.persistence.*;
import java.util.UUID;

@Entity @Table(name="social_channels", uniqueConstraints=@UniqueConstraint(name="uq_social_channel_brand_platform_handle", columnNames={"brand_id","platform","handle"}))
public class SocialChannel extends AuditedEntity {
    @Id @GeneratedValue(strategy=GenerationType.UUID) private UUID id;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="brand_id", nullable=false) private Brand brand;
    @Enumerated(EnumType.STRING) @Column(nullable=false, length=32) private SocialPlatform platform;
    @Column(length=120) private String handle;
    protected SocialChannel() {}
    public SocialChannel(Brand brand, SocialPlatform platform, String handle) { this.brand=brand; this.platform=platform; this.handle=handle; }
    public UUID getId() { return id; }
    public Brand getBrand() { return brand; }
    public void setBrand(Brand brand) { this.brand=brand; }
    public SocialPlatform getPlatform() { return platform; }
    public void setPlatform(SocialPlatform platform) { this.platform=platform; }
    public String getHandle() { return handle; }
    public void setHandle(String handle) { this.handle=handle; }
}
