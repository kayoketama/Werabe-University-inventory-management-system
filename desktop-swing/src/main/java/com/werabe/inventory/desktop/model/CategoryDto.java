package com.werabe.inventory.desktop.model;

import com.fasterxml.jackson.annotation.JsonAlias;

public class CategoryDto {
    @JsonAlias({"categoryId"})
    private Long id;
    @JsonAlias({"categoryName"})
    private String name;
    private String description;
    private Integer itemCount;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Integer getItemCount() { return itemCount; }
    public void setItemCount(Integer itemCount) { this.itemCount = itemCount; }

    @Override
    public String toString() {
        return name != null ? name : "Category";
    }
}
