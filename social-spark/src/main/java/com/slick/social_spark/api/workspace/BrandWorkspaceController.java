package com.slick.social_spark.api.workspace;

import com.slick.social_spark.api.workspace.WorkspaceDtos.*;
import com.slick.social_spark.service.BrandWorkspaceService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/brand")
public class BrandWorkspaceController {
    private final BrandWorkspaceService workspace;
    public BrandWorkspaceController(BrandWorkspaceService workspace) { this.workspace=workspace; }
    private UUID brandId(Jwt jwt) { return UUID.fromString(jwt.getSubject()); }

    @GetMapping("/pillars") public List<PillarResponse> pillars(@AuthenticationPrincipal Jwt jwt) { return workspace.listPillars(brandId(jwt)); }
    @PostMapping("/pillars") public ResponseEntity<PillarResponse> createPillar(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody PillarRequest request) { return ResponseEntity.status(HttpStatus.CREATED).body(workspace.createPillar(brandId(jwt),request)); }
    @PutMapping("/pillars/{id}") public PillarResponse updatePillar(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody PillarRequest request) { return workspace.updatePillar(brandId(jwt),id,request); }
    @DeleteMapping("/pillars/{id}") public ResponseEntity<Void> deletePillar(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) { workspace.deletePillar(brandId(jwt),id); return ResponseEntity.noContent().build(); }

    @GetMapping("/content-types") public List<ContentTypeResponse> contentTypes(@AuthenticationPrincipal Jwt jwt) { return workspace.listContentTypes(brandId(jwt)); }
    @PostMapping("/content-types") public ResponseEntity<ContentTypeResponse> createContentType(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ContentTypeRequest request) { return ResponseEntity.status(HttpStatus.CREATED).body(workspace.createContentType(brandId(jwt),request)); }
    @PutMapping("/content-types/{id}") public ContentTypeResponse updateContentType(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody ContentTypeRequest request) { return workspace.updateContentType(brandId(jwt),id,request); }
    @DeleteMapping("/content-types/{id}") public ResponseEntity<Void> deleteContentType(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) { workspace.deleteContentType(brandId(jwt),id); return ResponseEntity.noContent().build(); }
    @PutMapping("/strategy") public StrategyResponse replaceStrategy(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ReplaceStrategyRequest request) { return workspace.replaceStrategy(brandId(jwt), request); }

    @GetMapping("/channels") public List<ChannelResponse> channels(@AuthenticationPrincipal Jwt jwt) { return workspace.listChannels(brandId(jwt)); }
    @PostMapping("/channels") public ResponseEntity<ChannelResponse> createChannel(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ChannelRequest request) { return ResponseEntity.status(HttpStatus.CREATED).body(workspace.createChannel(brandId(jwt),request)); }
    @PutMapping("/channels") public List<ChannelResponse> replaceChannels(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ReplaceChannelsRequest request) { return workspace.replaceChannels(brandId(jwt), request); }
    @PutMapping("/channels/{id}") public ChannelResponse updateChannel(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody ChannelRequest request) { return workspace.updateChannel(brandId(jwt),id,request); }
    @DeleteMapping("/channels/{id}") public ResponseEntity<Void> deleteChannel(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) { workspace.deleteChannel(brandId(jwt),id); return ResponseEntity.noContent().build(); }

    @GetMapping("/channels/{channelId}/templates") public List<TemplateResponse> templates(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID channelId) { return workspace.listTemplates(brandId(jwt),channelId); }
    @PostMapping("/channels/{channelId}/templates") public ResponseEntity<TemplateResponse> createTemplate(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID channelId, @Valid @RequestBody TemplateRequest request) { return ResponseEntity.status(HttpStatus.CREATED).body(workspace.createTemplate(brandId(jwt),channelId,request)); }
    @PutMapping("/channels/{channelId}/templates/{id}") public TemplateResponse updateTemplate(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID channelId, @PathVariable UUID id, @Valid @RequestBody TemplateRequest request) { return workspace.updateTemplate(brandId(jwt),channelId,id,request); }
    @DeleteMapping("/channels/{channelId}/templates/{id}") public ResponseEntity<Void> deleteTemplate(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID channelId, @PathVariable UUID id) { workspace.deleteTemplate(brandId(jwt),channelId,id); return ResponseEntity.noContent().build(); }

    @GetMapping("/ideas") public List<IdeaResponse> ideas(@AuthenticationPrincipal Jwt jwt) { return workspace.listIdeas(brandId(jwt)); }
    @PostMapping("/ideas") public ResponseEntity<IdeaResponse> createIdea(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody IdeaRequest request) { return ResponseEntity.status(HttpStatus.CREATED).body(workspace.createIdea(brandId(jwt),request)); }
    @PutMapping("/ideas/{id}") public IdeaResponse updateIdea(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody IdeaRequest request) { return workspace.updateIdea(brandId(jwt),id,request); }
    @DeleteMapping("/ideas/{id}") public ResponseEntity<Void> deleteIdea(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) { workspace.deleteIdea(brandId(jwt),id); return ResponseEntity.noContent().build(); }

    @GetMapping("/journal-entries") public List<JournalEntryResponse> journalEntries(@AuthenticationPrincipal Jwt jwt) { return workspace.listJournalEntries(brandId(jwt)); }
    @PostMapping("/journal-entries") public ResponseEntity<JournalEntryResponse> createJournalEntry(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody JournalEntryRequest request) { return ResponseEntity.status(HttpStatus.CREATED).body(workspace.createJournalEntry(brandId(jwt),request)); }
    @PutMapping("/journal-entries/{id}") public JournalEntryResponse updateJournalEntry(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody JournalEntryRequest request) { return workspace.updateJournalEntry(brandId(jwt),id,request); }
    @DeleteMapping("/journal-entries/{id}") public ResponseEntity<Void> deleteJournalEntry(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) { workspace.deleteJournalEntry(brandId(jwt),id); return ResponseEntity.noContent().build(); }

    @GetMapping("/drafts") public List<DraftResponse> drafts(@AuthenticationPrincipal Jwt jwt) { return workspace.listDrafts(brandId(jwt)); }
    @PostMapping("/drafts") public ResponseEntity<DraftResponse> createDraft(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody DraftRequest request) { return ResponseEntity.status(HttpStatus.CREATED).body(workspace.createDraft(brandId(jwt),request)); }
    @PutMapping("/drafts/{id}") public DraftResponse updateDraft(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id, @Valid @RequestBody DraftRequest request) { return workspace.updateDraft(brandId(jwt),id,request); }
    @DeleteMapping("/drafts/{id}") public ResponseEntity<Void> deleteDraft(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID id) { workspace.deleteDraft(brandId(jwt),id); return ResponseEntity.noContent().build(); }
}
