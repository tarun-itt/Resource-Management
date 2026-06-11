package com.prm.infrastructure.persistence.adapter;

import com.prm.domain.model.Milestone;
import com.prm.domain.repository.MilestoneRepository;
import com.prm.infrastructure.persistence.jpa.MilestoneSpringDataRepository;
import com.prm.infrastructure.persistence.mapper.MilestoneMapper;

import org.springframework.stereotype.Component;

import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * JPA-backed implementation of the domain MilestoneRepository port.
 */
@Component
public class MilestoneRepositoryAdapter implements MilestoneRepository {

    private final MilestoneSpringDataRepository springDataRepository;

    public MilestoneRepositoryAdapter(MilestoneSpringDataRepository springDataRepository) {
        this.springDataRepository = springDataRepository;
    }

    @Override
    public Milestone save(Milestone milestone) {
        return MilestoneMapper.toDomain(
                springDataRepository.save(MilestoneMapper.toJpaEntity(milestone)));
    }

    @Override
    public Optional<Milestone> findById(Integer milestoneId) {
        return springDataRepository.findById(milestoneId)
                .map(MilestoneMapper::toDomain);
    }

    @Override
    public List<Milestone> findByProjectId(Integer projectId) {
        return springDataRepository.findByProjectIdAndIsActiveTrue(projectId).stream()
                .map(MilestoneMapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void softDeleteById(Integer milestoneId) {
        springDataRepository.softDeleteById(milestoneId);
    }
}
