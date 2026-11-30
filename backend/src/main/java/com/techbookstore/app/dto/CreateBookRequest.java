package com.techbookstore.app.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

@JsonIgnoreProperties(ignoreUnknown = true)
public class CreateBookRequest {

    @NotBlank
    @Pattern(regexp = "[0-9]{13}")
    private String isbn13;

    @NotBlank
    @Size(max = 255)
    private String title;

    @Size(max = 255)
    private String titleEn;

    @Valid
    private PublisherReference publisher;

    private LocalDate publicationDate;

    @Positive
    private Integer edition;

    @DecimalMin("0.00")
    @Digits(integer = 8, fraction = 2)
    private BigDecimal listPrice;

    @DecimalMin("0.00")
    @Digits(integer = 8, fraction = 2)
    private BigDecimal sellingPrice;

    @Positive
    private Integer pages;

    @Pattern(regexp = "BEGINNER|INTERMEDIATE|ADVANCED")
    private String level;

    @Size(max = 100)
    private String versionInfo;

    @Size(max = 500)
    private String sampleCodeUrl;

    public String getIsbn13() { return isbn13; }
    public void setIsbn13(String isbn13) { this.isbn13 = isbn13; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getTitleEn() { return titleEn; }
    public void setTitleEn(String titleEn) { this.titleEn = titleEn; }
    public PublisherReference getPublisher() { return publisher; }
    public void setPublisher(PublisherReference publisher) { this.publisher = publisher; }
    public LocalDate getPublicationDate() { return publicationDate; }
    public void setPublicationDate(LocalDate publicationDate) { this.publicationDate = publicationDate; }
    public Integer getEdition() { return edition; }
    public void setEdition(Integer edition) { this.edition = edition; }
    public BigDecimal getListPrice() { return listPrice; }
    public void setListPrice(BigDecimal listPrice) { this.listPrice = listPrice; }
    public BigDecimal getSellingPrice() { return sellingPrice; }
    public void setSellingPrice(BigDecimal sellingPrice) { this.sellingPrice = sellingPrice; }
    public Integer getPages() { return pages; }
    public void setPages(Integer pages) { this.pages = pages; }
    public String getLevel() { return level; }
    public void setLevel(String level) { this.level = level; }
    public String getVersionInfo() { return versionInfo; }
    public void setVersionInfo(String versionInfo) { this.versionInfo = versionInfo; }
    public String getSampleCodeUrl() { return sampleCodeUrl; }
    public void setSampleCodeUrl(String sampleCodeUrl) { this.sampleCodeUrl = sampleCodeUrl; }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class PublisherReference {
        @NotNull
        @Positive
        private Long id;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
    }
}
