package com.splitwise.controller;

import com.splitwise.dto.GroupDTO;
import com.splitwise.dto.request.CreateGroupRequest;
import com.splitwise.dto.response.ApiResponse;
import com.splitwise.dto.response.ListResponse;
import com.splitwise.model.Group;
import com.splitwise.security.UserDetailsImpl;
import com.splitwise.service.GroupService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/groups")
@RequiredArgsConstructor
public class GroupController {

    private static final List<String> SUPPORTED_GROUP_SORT_FIELDS =
            List.of("name", "createdAt", "updatedAt");
    private static final List<String> SUPPORTED_GROUP_FILTERS = List.of("name");
    
    private final GroupService groupService;
    
    @PostMapping
    public ResponseEntity<ApiResponse<GroupDTO>> createGroup(
            @Valid @RequestBody CreateGroupRequest request,
            Authentication authentication) {
        UserDetailsImpl userDetails = (UserDetailsImpl) authentication.getPrincipal();
        Group group = groupService.createGroup(request, userDetails.getUserId());
        GroupDTO groupDTO = groupService.convertToDTO(group);

        ApiResponse<GroupDTO> response = ApiResponse.<GroupDTO>builder()
                .success(true)
                .message("Group created successfully")
                .data(groupDTO)
                .statusCode(HttpStatus.CREATED.value())
                .build();
        
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }
    
    @GetMapping("/{groupId}")
    public ResponseEntity<ApiResponse<GroupDTO>> getGroup(
            @PathVariable Long groupId,
            Authentication authentication) {
        UserDetailsImpl userDetails = (UserDetailsImpl) authentication.getPrincipal();
        Group group = groupService.requireMember(groupId, userDetails.getUserId());
        GroupDTO groupDTO = groupService.convertToDTO(group);
        
        ApiResponse<GroupDTO> response = ApiResponse.<GroupDTO>builder()
                .success(true)
                .message("Group fetched successfully")
                .data(groupDTO)
                .statusCode(HttpStatus.OK.value())
                .build();
        
        return new ResponseEntity<>(response, HttpStatus.OK);
    }
    
    @GetMapping("/user/groups")
    public ResponseEntity<ListResponse<GroupDTO>> getUserGroups(
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") String sortDirection,
            @RequestParam(required = false) String name) {
        if (page < 0) {
            throw new IllegalArgumentException("Page must be zero or greater");
        }
        if (size < 1 || size > 100) {
            throw new IllegalArgumentException("Page size must be between 1 and 100");
        }
        if (!SUPPORTED_GROUP_SORT_FIELDS.contains(sortBy)) {
            throw new IllegalArgumentException(
                    "Unsupported sort field. Supported fields: " + SUPPORTED_GROUP_SORT_FIELDS);
        }

        Sort.Direction direction = Sort.Direction.fromString(sortDirection);
        String normalizedName = StringUtils.hasText(name) ? name.trim() : null;
        Map<String, String> appliedFilters = new LinkedHashMap<>();
        if (normalizedName != null) {
            appliedFilters.put("name", normalizedName);
        }

        UserDetailsImpl userDetails = (UserDetailsImpl) authentication.getPrincipal();
        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sortBy));
        Page<GroupDTO> groups = groupService.getUserGroups(
                userDetails.getUserId(), normalizedName, pageable);

        ListResponse<GroupDTO> response = new ListResponse<>(
                new ListResponse.SortInfo(
                        SUPPORTED_GROUP_SORT_FIELDS, sortBy, direction.name()),
                new ListResponse.FilterInfo(SUPPORTED_GROUP_FILTERS, appliedFilters),
                HttpStatus.OK.value(),
                groups.getContent(),
                new ListResponse.Metadata(
                        groups.getTotalElements(),
                        groups.getNumber(),
                        groups.getSize(),
                        groups.getTotalPages())
        );

        return new ResponseEntity<>(response, HttpStatus.OK);
    }
    
    @PostMapping("/{groupId}/members/{userId}")
    public ResponseEntity<ApiResponse<String>> addMemberToGroup(
            @PathVariable Long groupId,
            @PathVariable Long userId,
            Authentication authentication) {
        UserDetailsImpl userDetails = (UserDetailsImpl) authentication.getPrincipal();
        groupService.addMemberToGroup(groupId, userId, userDetails.getUserId());
        
        ApiResponse<String> response = ApiResponse.<String>builder()
                .success(true)
                .message("Member added successfully") 
                .statusCode(HttpStatus.OK.value())
                .build();
        
        return new ResponseEntity<>(response, HttpStatus.OK);
    }
}