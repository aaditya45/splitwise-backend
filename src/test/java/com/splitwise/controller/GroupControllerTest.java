package com.splitwise.controller;

import com.splitwise.dto.GroupDTO;
import com.splitwise.dto.response.ListResponse;
import com.splitwise.security.UserDetailsImpl;
import com.splitwise.service.GroupService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class GroupControllerTest {

    @Test
    void getUserGroupsReturnsPageAndAppliedOptions() {
        GroupService groupService = mock(GroupService.class);
        Authentication authentication = mock(Authentication.class);
        UserDetailsImpl userDetails = mock(UserDetailsImpl.class);
        when(authentication.getPrincipal()).thenReturn(userDetails);
        when(userDetails.getUserId()).thenReturn(12L);

        GroupDTO group = new GroupDTO(1L, "Trip", null, null, null, java.util.Set.of(), null, null);
        Page<GroupDTO> groupPage = new PageImpl<>(List.of(group), Pageable.ofSize(2).withPage(1), 5);
        when(groupService.getUserGroups(eq(12L), eq("trip"), any(Pageable.class)))
                .thenReturn(groupPage);

        GroupController controller = new GroupController(groupService);
        var response = controller.getUserGroups(authentication, 1, 2, "name", "ASC", " trip ");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        ListResponse<GroupDTO> body = response.getBody();
        assertEquals(200, body.statusCode());
        assertEquals(List.of(group), body.data());
        assertEquals(List.of("name", "createdAt", "updatedAt"), body.sort().supported());
        assertEquals("name", body.sort().field());
        assertEquals("ASC", body.sort().direction());
        assertEquals(List.of("name"), body.filters().supported());
        assertEquals(Map.of("name", "trip"), body.filters().applied());
        assertEquals(5, body.meta().totalElements());
        assertEquals(1, body.meta().page());
        assertEquals(2, body.meta().size());
        assertEquals(3, body.meta().totalPages());

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(groupService).getUserGroups(eq(12L), eq("trip"), pageable.capture());
        assertEquals("name", pageable.getValue().getSort().getOrderFor("name").getProperty());
        assertEquals(Sort.Direction.ASC, pageable.getValue().getSort().getOrderFor("name").getDirection());
    }

    @Test
    void getUserGroupsRejectsUnsupportedSortField() {
        GroupService groupService = mock(GroupService.class);
        GroupController controller = new GroupController(groupService);

        assertThrows(IllegalArgumentException.class,
                () -> controller.getUserGroups(mock(Authentication.class), 0, 20, "email", "ASC", null));
        verifyNoInteractions(groupService);
    }
}
