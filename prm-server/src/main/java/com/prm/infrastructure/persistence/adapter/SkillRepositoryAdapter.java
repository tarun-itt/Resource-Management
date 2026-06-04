package com.prm.infrastructure.persistence.adapter;

import com.prm.domain.model.Skill;
import com.prm.domain.repository.SkillRepository;
import com.prm.infrastructure.persistence.jpa.SkillSpringDataRepository;
import com.prm.infrastructure.persistence.mapper.SkillMapper;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * JPA-backed implementation of the domain SkillRepository port.
 */
@Component
public class SkillRepositoryAdapter implements SkillRepository {

    private final SkillSpringDataRepository springDataRepository;

    public SkillRepositoryAdapter(SkillSpringDataRepository springDataRepository) {
        this.springDataRepository = springDataRepository;
    }

    @Override
    public Skill save(Skill skill) {
        return SkillMapper.toDomain(
                springDataRepository.save(SkillMapper.toJpaEntity(skill)));
    }

    @Override
    public Optional<Skill> findById(Integer skillId) {
        return springDataRepository.findById(skillId)
                .map(SkillMapper::toDomain);
    }

    @Override
    public Optional<Skill> findByName(String name) {
        return springDataRepository.findByName(name)
                .map(SkillMapper::toDomain);
    }

    @Override
    public List<Skill> findAll() {
        return springDataRepository.findAll().stream()
                .map(SkillMapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public boolean existsByName(String name) {
        return springDataRepository.existsByName(name);
    }
}
