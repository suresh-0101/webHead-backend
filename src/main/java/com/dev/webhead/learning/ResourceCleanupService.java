package com.dev.webhead.learning;

import com.dev.webhead.community.Community;
import org.springframework.stereotype.Service;

@Service
public class ResourceCleanupService {
    private final ModuleRepository modules;
    private final ResourceRepository resources;
    private final ResourceFileStorage files;

    public ResourceCleanupService(ModuleRepository modules, ResourceRepository resources, ResourceFileStorage files) {
        this.modules = modules;
        this.resources = resources;
        this.files = files;
    }

    public void deleteModuleFiles(LearningModule module) {
        resources.findByModule(module).stream()
                .map(LearningResource::getFileKey)
                .filter(key -> key != null)
                .forEach(files::delete);
    }

    public void deleteCommunityFiles(Community community) {
        modules.findByCommunityOrderByPositionAsc(community).forEach(this::deleteModuleFiles);
    }
}
