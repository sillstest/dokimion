package com.testquack.services;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.testquack.beans.Sequencer;
import com.testquack.dal.SequencerRepository;

import static java.lang.String.format;
import static org.apache.commons.lang3.StringUtils.isEmpty;

@Service
public class SequencerService {

    @Autowired
    private EntityLocks entityLocks;

    @Autowired
    private SequencerRepository repository;

    private final long LOCK_TTL = 5;

    public Sequencer create(String organizationId, String projectId){
        String sequencerId = getSquencerId(organizationId, projectId);
        try (EntityLocks.Held ignored = entityLocks.acquire(getLockId(sequencerId), LOCK_TTL)) {
            return repository.save(new Sequencer().withId(sequencerId));
        }
    }

    public Sequencer increment(String organizationId, String projectId){
        String sequencerId = getSquencerId(organizationId, projectId);
        try (EntityLocks.Held ignored = entityLocks.acquire(getLockId(sequencerId), LOCK_TTL)) {
            Sequencer sequencer = repository.findById(sequencerId).orElse(new Sequencer().withId(sequencerId));
            sequencer.setIndex(sequencer.getIndex() + 1);
            return repository.save(sequencer);
        }
    }

    private String getLockId(String projectId){
        return format("sequencer-%s", projectId);
    }

    private String getSquencerId(String organizationId, String projectId) {
        return isEmpty(organizationId) ? projectId : organizationId + "_" + projectId;
    }
}
