package com.webstore.domain;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "genders")
public class Gender extends NamedEntity {
}
