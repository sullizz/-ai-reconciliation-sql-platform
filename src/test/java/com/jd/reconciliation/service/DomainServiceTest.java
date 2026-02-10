package com.jd.reconciliation.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.jd.reconciliation.dto.DomainRelationCreateRequest;
import com.jd.reconciliation.entity.DomainRelation;
import com.jd.reconciliation.mapper.DomainRelationMapper;
import com.jd.reconciliation.mapper.TableInfoMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class DomainServiceTest {

    @SuppressWarnings("unchecked")
    private LambdaQueryWrapper<DomainRelation> anyLambdaQueryWrapper() {
        return any(LambdaQueryWrapper.class);
    }

    @Mock
    private DomainRelationMapper domainRelationMapper;

    @Mock
    private TableInfoMapper tableInfoMapper;

    @InjectMocks
    private DomainService domainService;

    @Test
    void createRelation_allowsDuplicateSourceAndTargetPair() {
        DomainRelationCreateRequest request = new DomainRelationCreateRequest();
        request.setSourceDomainId(10L);
        request.setTargetDomainId(20L);


        assertDoesNotThrow(() -> domainService.createRelation(request, "tester"));

        ArgumentCaptor<DomainRelation> relationCaptor = ArgumentCaptor.forClass(DomainRelation.class);
        verify(domainRelationMapper).insert(relationCaptor.capture());
        verify(domainRelationMapper, never()).selectCount(anyLambdaQueryWrapper());

        DomainRelation relation = relationCaptor.getValue();
        assertEquals(10L, relation.getSourceDomainId());
        assertEquals(20L, relation.getTargetDomainId());
        assertEquals("tester", relation.getCreatedBy());
    }
}
