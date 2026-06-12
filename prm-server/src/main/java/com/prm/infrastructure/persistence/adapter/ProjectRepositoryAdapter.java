package com.prm.infrastructure.persistence.adapter;

import com.prm.domain.model.Project;
import com.prm.domain.repository.ProjectRepository;
import com.prm.infrastructure.persistence.jpa.ProjectSpringDataRepository;
import com.prm.infrastructure.persistence.mapper.ProjectMapper;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * JPA-backed implementation of the domain ProjectRepository port.
 */
@Component
public class ProjectRepositoryAdapter implements ProjectRepository {

    private final ProjectSpringDataRepository springDataRepository;

    public ProjectRepositoryAdapter(ProjectSpringDataRepository springDataRepository) {
        this.springDataRepository = springDataRepository;
    }

    @Override
    public Project save(Project project) {
        return ProjectMapper.toDomain(
                springDataRepository.save(ProjectMapper.toJpaEntity(project)));
    }

    @Override
    public Optional<Project> findById(Integer projectId) {
        return springDataRepository.findById(projectId)
                .map(ProjectMapper::toDomain);
    }

    @Override
    public List<Project> findAll() {
        return springDataRepository.findAll().stream()
                .map(ProjectMapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<Project> findByManagerId(Integer managerId) {
        return springDataRepository.findByManagerId(managerId).stream()
                .map(ProjectMapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<Project> findActiveAtRiskUnnotified() {
        return springDataRepository.findActiveAtRiskUnnotified().stream()
                .map(ProjectMapper::toDomain)
                .collect(Collectors.toList());
    }
}
