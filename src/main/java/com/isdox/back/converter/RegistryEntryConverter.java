package com.isdox.back.converter;

import com.isdox.back.domain.RegistryEntry;
import com.isdox.back.dto.registry.RegistryEntryResponseDTO;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import static com.isdox.back.converter.UserConverter.toUserResponseDTO;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class RegistryEntryConverter {

    public static RegistryEntryResponseDTO toRegistryEntryResponseDTO(RegistryEntry registryEntry) {
        if (registryEntry == null) {
            return null;
        }

        return new RegistryEntryResponseDTO(
                registryEntry.getId(),
                registryEntry.getRegistrationNumber(),
                registryEntry.getRegistrationYear(),
                registryEntry.getRegistrationDate(),
                registryEntry.getExternalDocNumber(),
                registryEntry.getSender(),
                registryEntry.getSummary(),
                registryEntry.getDispatchDate(),
                registryEntry.getRecipient(),
                registryEntry.getLinkedRegistrationNumber(),
                toUserResponseDTO(registryEntry.getRegisteredBy())
        );
    }
}
