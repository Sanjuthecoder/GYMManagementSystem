package com.batch2.gymmanagement.controller;

import com.batch2.gymmanagement.dto.MemberRequest;
import com.batch2.gymmanagement.dto.MemberResponse;
import com.batch2.gymmanagement.service.MemberService;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/members")
@Validated
public class MemberController {

    private final MemberService service;

    public MemberController(MemberService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<MemberResponse> register(@Valid @RequestBody MemberRequest req) {
        MemberResponse created = service.createMember(req);
        return ResponseEntity.created(URI.create("/members/" + created.getMemberId())).body(created);
    }

    @PutMapping("/{memberId}")
    public ResponseEntity<MemberResponse> update(@PathVariable Long memberId, @Valid @RequestBody MemberRequest req) {
        MemberResponse updated = service.updateMember(memberId, req);
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/{memberId}")
    public ResponseEntity<Object> delete(@PathVariable Long memberId) {
        service.deleteMember(memberId);
        return ResponseEntity.ok().body(java.util.Map.of("message", "Member deleted"));
    }

    @GetMapping
    public ResponseEntity<List<MemberResponse>> getAll() {
        return ResponseEntity.ok(service.getAllMembers());
    }

    @PostMapping("/{memberId}/renew")
    public ResponseEntity<MemberResponse> renew(@PathVariable Long memberId) {
        MemberResponse resp = service.renewMembership(memberId);
        return ResponseEntity.ok(resp);
    }
}
