package com.srk.traveler.backend.catalog;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "service_listings")
public class ServiceListing {

    @Id
    @Column(length = 40)
    private String id;

    @Column(nullable = false, length = 20)
    private String category;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, length = 100)
    private String country;

    @Column(nullable = false, length = 160)
    private String location;

    @Column(nullable = false, length = 8)
    private String rating;

    @Column(nullable = false, length = 60)
    private String price;

    @Column(nullable = false, length = 1000)
    private String image;

    @Column(nullable = false, columnDefinition = "text")
    private String description;

    @Column(name = "agency_id")
    private Long agencyId;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "service_listing_facilities", joinColumns = @JoinColumn(name = "service_id"))
    @OrderColumn(name = "facility_order")
    @Column(name = "facility", nullable = false, length = 120)
    private List<String> facilities = new ArrayList<>();

    protected ServiceListing() {
    }

    public ServiceListing(
            String id,
            String category,
            String name,
            String country,
            String location,
            String rating,
            String price,
            String image,
            String description,
            List<String> facilities
    ) {
        this(id, category, name, country, location, rating, price, image, description, facilities, null);
    }

    public ServiceListing(
            String id,
            String category,
            String name,
            String country,
            String location,
            String rating,
            String price,
            String image,
            String description,
            List<String> facilities,
            Long agencyId
    ) {
        this.id = id;
        this.category = category;
        this.name = name;
        this.country = country;
        this.location = location;
        this.rating = rating;
        this.price = price;
        this.image = image;
        this.description = description;
        this.facilities = new ArrayList<>(facilities);
        this.agencyId = agencyId;
    }

    public String getId() {
        return id;
    }

    public String getCategory() {
        return category;
    }

    public String getName() {
        return name;
    }

    public String getCountry() {
        return country;
    }

    public String getLocation() {
        return location;
    }

    public String getRating() {
        return rating;
    }

    public String getPrice() {
        return price;
    }

    public String getImage() {
        return image;
    }

    public String getDescription() {
        return description;
    }

    public Long getAgencyId() {
        return agencyId;
    }

    public List<String> getFacilities() {
        return List.copyOf(facilities);
    }

    public void update(
            String category,
            String name,
            String country,
            String location,
            String rating,
            String price,
            String image,
            String description,
            List<String> facilities
    ) {
        this.category = category;
        this.name = name;
        this.country = country;
        this.location = location;
        this.rating = rating;
        this.price = price;
        this.image = image;
        this.description = description;
        this.facilities.clear();
        this.facilities.addAll(facilities);
    }
}
