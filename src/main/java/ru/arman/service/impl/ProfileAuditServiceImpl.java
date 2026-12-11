package ru.arman.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.arman.dto.response.ProfileAuditPageResponse;
import ru.arman.dto.response.ProfileAuditResponse;
import ru.arman.entity.ProfileAudit;
import ru.arman.mapper.ProfileAuditMapper;
import ru.arman.pagination.CursorCodec;
import ru.arman.pagination.CursorPosition;
import ru.arman.repository.ProfileAuditRepository;
import ru.arman.repository.CustomerProfileRepository;
import ru.arman.exception.ProfileNotFoundException;
import ru.arman.service.ProfileAuditService;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProfileAuditServiceImpl implements ProfileAuditService {
    private static final int PAGE_SIZE = 20;

    private final ProfileAuditRepository profileAuditRepository;
    private final CustomerProfileRepository customerProfileRepository;
    private final ProfileAuditMapper profileAuditMapper;
    private final CursorCodec cursorCodec;

    @Override
    public ProfileAuditPageResponse getAuditHistory(
            UUID customerId,
            CursorPosition cursor) {
        customerProfileRepository.findByCustomerIdAndIsActiveTrue(customerId)
                .orElseThrow(() -> new ProfileNotFoundException(
                        "Активный профиль клиента не найден: " + customerId
                ));

        List<ProfileAudit> audits;

        if (cursor == null) {
            audits = profileAuditRepository.findFirstPage(
                    customerId,
                    PageRequest.of(0, PAGE_SIZE + 1)
            );
        } else {
            audits = profileAuditRepository.findNextPage(
                    customerId,
                    cursor.createdAt(),
                    cursor.id(),
                    PageRequest.of(0, PAGE_SIZE + 1)
            );
        }

        boolean hasNext = audits.size() > PAGE_SIZE;

        if (hasNext) {
            audits = audits.subList(0, PAGE_SIZE);
        }

        String nextCursor = null;

        if (hasNext) {
            ProfileAudit lastAudit = audits.getLast();

            nextCursor = cursorCodec.encode(
                    new CursorPosition(
                            lastAudit.getCreatedAt(),
                            lastAudit.getId()
                    )
            );
        }

        List<ProfileAuditResponse> items = audits.stream()
                .map(profileAuditMapper::toResponse)
                .toList();

        return new ProfileAuditPageResponse(
                items,
                nextCursor,
                hasNext
        );
    }
}