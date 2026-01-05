package com.batch2.gymmanagement.service;

import com.batch2.gymmanagement.dto.MemberRequest;
import com.batch2.gymmanagement.dto.MemberResponse;
import com.batch2.gymmanagement.entity.Member;
import com.batch2.gymmanagement.entity.MembershipType;
import com.batch2.gymmanagement.entity.Status;
import com.batch2.gymmanagement.exception.BadRequestException;
import com.batch2.gymmanagement.exception.ConflictException;
import com.batch2.gymmanagement.exception.NotFoundException;
import com.batch2.gymmanagement.repository.MemberRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class MemberService {

    private final MemberRepository repository;

    public MemberService(MemberRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public MemberResponse createMember(MemberRequest req) {
        // Create a new Member from the incoming request.
        // This method applies basic business rules and calculates expiry.
        MembershipType type = parseMembershipType(req.getMembershipType());
        LocalDate join = req.getJoinDate() != null ? req.getJoinDate() : LocalDate.now();
        LocalDate expiry = req.getExpiryDate() != null ? req.getExpiryDate() : calculateExpiry(join, type);

        Member m = new Member();
        m.setFullName(req.getFullName());
        // set contact details
        m.setPhoneNumber(req.getPhoneNumber());
        m.setEmail(req.getEmail());
        m.setMembershipType(type);
        m.setJoinDate(join);
        m.setExpiryDate(expiry);
        m.setStatus(expiry.isBefore(LocalDate.now()) ? Status.Expired : Status.Active);
        m.setCreatedAt(LocalDateTime.now());

        Member saved = repository.save(m);
        return toResponse(saved);
    }

    @Transactional
    public MemberResponse updateMember(Long id, MemberRequest req) {
        // Update allowed fields on an existing member.
        // Only non-null/meaningful values from the request are applied.
        Member m = repository.findById(id).orElseThrow(() -> new NotFoundException("Member not found"));
        if (req.getFullName() != null && !req.getFullName().isBlank()) m.setFullName(req.getFullName());
        if (req.getPhoneNumber() != null) m.setPhoneNumber(req.getPhoneNumber());
        if (req.getEmail() != null) m.setEmail(req.getEmail());
        if (req.getMembershipType() != null) m.setMembershipType(parseMembershipType(req.getMembershipType()));
        if (req.getJoinDate() != null) m.setJoinDate(req.getJoinDate());
        if (req.getExpiryDate() != null) m.setExpiryDate(req.getExpiryDate());
        // update status based on expiry
        m.setStatus(m.getExpiryDate() != null && m.getExpiryDate().isBefore(LocalDate.now()) ? Status.Expired : Status.Active);

        Member saved = repository.save(m);
        return toResponse(saved);
    }

    @Transactional
    public void deleteMember(Long id) {
        Member m = repository.findById(id).orElseThrow(() -> new NotFoundException("Member not found"));
        // business rule: member must not be deleted if active
        if (m.getStatus() == Status.Active) {
            throw new ConflictException("Active members cannot be deleted");
        }
        repository.delete(m);
    }

    @Transactional(readOnly = true)
    public List<MemberResponse> getAllMembers() {
        return repository.findAll().stream().map(this::toResponse).collect(Collectors.toList());
    }

    @Transactional
    public MemberResponse renewMembership(Long id) {
        Member m = repository.findById(id).orElseThrow(() -> new NotFoundException("Member not found"));
        MembershipType type = m.getMembershipType();
        if (type == null) throw new BadRequestException("Invalid membership type");

        int monthsToAdd = switch (type) {
            case Monthly -> 1;
            case Quarterly -> 3;
            case Yearly -> 12;
        };

        LocalDate today = LocalDate.now();
        LocalDate base = (m.getExpiryDate() != null && (m.getExpiryDate().isAfter(today) || m.getExpiryDate().isEqual(today)))
                ? m.getExpiryDate() : today;

        LocalDate newExpiry = base.plusMonths(monthsToAdd);
        m.setExpiryDate(newExpiry);
        m.setStatus(Status.Active);

        Member saved = repository.save(m);
        return toResponse(saved);
    }

    private MembershipType parseMembershipType(String t) {
        if (t == null) throw new BadRequestException("membershipType is required");
        try {
            return MembershipType.valueOf(t.substring(0, 1).toUpperCase() + t.substring(1).toLowerCase());
        } catch (Exception ex) {
            throw new BadRequestException("Invalid membership type");
        }
    }

    private LocalDate calculateExpiry(LocalDate from, MembershipType type) {
        return switch (type) {
            case Monthly -> from.plusMonths(1);
            case Quarterly -> from.plusMonths(3);
            case Yearly -> from.plusMonths(12);
        };
    }

    private MemberResponse toResponse(Member m) {
        MemberResponse r = new MemberResponse();
        r.setMemberId(m.getMemberId());
        r.setFullName(m.getFullName());
        r.setPhoneNumber(m.getPhoneNumber());
        r.setEmail(m.getEmail());
        r.setMembershipType(m.getMembershipType());
        r.setJoinDate(m.getJoinDate());
        r.setExpiryDate(m.getExpiryDate());
        r.setStatus(m.getStatus());
        r.setCreatedAt(m.getCreatedAt());
        return r;
    }
}
