package org.magasbook.user.dto.response;

import java.util.UUID;

public record AddressResponse(UUID id, String city, String street, String house, String apartment, String postalCode) {
}
