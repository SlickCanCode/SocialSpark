package com.slick.social_spark.service;

import com.slick.social_spark.api.ApiResourceNotFoundException;
import com.slick.social_spark.api.workspace.WorkspaceDtos.*;
import com.slick.social_spark.exception.PillarAlreadyAssignedException;
import com.slick.social_spark.model.*;
import com.slick.social_spark.repository.*;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class BrandWorkspaceService {
    private final BrandRepository brands;
    private final ContentPillarRepository pillars;
    private final ContentTypeRepository contentTypes;
    private final SocialChannelRepository channels;
    private final PostTemplateRepository templates;
    private final BrainstormIdeaRepository ideas;
    private final JournalEntryRepository journalEntries;
    private final ContentDraftRepository drafts;

    public BrandWorkspaceService(BrandRepository brands, ContentPillarRepository pillars, ContentTypeRepository contentTypes, SocialChannelRepository channels,
            PostTemplateRepository templates, BrainstormIdeaRepository ideas, JournalEntryRepository journalEntries, ContentDraftRepository drafts) {
        this.brands=brands; this.pillars=pillars; this.contentTypes=contentTypes; this.channels=channels; this.templates=templates; this.ideas=ideas; this.journalEntries=journalEntries; this.drafts=drafts;
    }

    public List<PillarResponse> listPillars(UUID brandId) { requireBrand(brandId); return pillars.findAllByBrandIdOrderByName(brandId).stream().map(PillarResponse::from).toList(); }
    public PillarResponse createPillar(UUID brandId, PillarRequest req) { return PillarResponse.from(pillars.save(new ContentPillar(requireBrand(brandId), req.name().trim(), req.description()))); }
    public PillarResponse updatePillar(UUID brandId, UUID id, PillarRequest req) { ContentPillar p=pillar(brandId,id); p.setName(req.name().trim()); p.setDescription(req.description()); return PillarResponse.from(p); }
    public void deletePillar(UUID brandId, UUID id) { pillars.delete(pillar(brandId,id)); }

    public List<ContentTypeResponse> listContentTypes(UUID brandId) { requireBrand(brandId); return contentTypes.findAllByBrandIdOrderByName(brandId).stream().map(ContentTypeResponse::from).toList(); }
    public ContentTypeResponse createContentType(UUID brandId, ContentTypeRequest req) {
        ContentType type=new ContentType(requireBrand(brandId), req.name().trim(), req.description());
        type.setPillars(resolvePillarsForType(brandId, req.pillarIds(), type));
        return ContentTypeResponse.from(contentTypes.save(type));
    }
    public ContentTypeResponse updateContentType(UUID brandId, UUID id, ContentTypeRequest req) {
        ContentType type=contentType(brandId, id);
        type.setName(req.name().trim()); type.setDescription(req.description());
        type.setPillars(resolvePillarsForType(brandId, req.pillarIds(), type));
        return ContentTypeResponse.from(type);
    }
    public void deleteContentType(UUID brandId, UUID id) { contentTypes.delete(contentType(brandId, id)); }

    /**
     * Atomically replaces the brand's content types and owned pillars in a single
     * transaction, preserving UUIDs for retained items and removing deselected ones.
     */
    public StrategyResponse replaceStrategy(UUID brandId, ReplaceStrategyRequest req) {
        Brand brand = requireBrand(brandId);
        List<ContentType> existingTypes = contentTypes.findAllByBrandIdOrderByName(brandId);
        List<ContentPillar> existingPillars = pillars.findAllByBrandIdOrderByName(brandId);

        Map<String, StrategyItemRequest> dedupedItems = new LinkedHashMap<>();
        for (StrategyItemRequest item : req.contentTypes()) {
            String key = item.name().trim().toLowerCase(Locale.ROOT);
            dedupedItems.putIfAbsent(key, item);
        }

        Set<UUID> keptTypeIds = new LinkedHashSet<>();
        Set<UUID> keptPillarIds = new LinkedHashSet<>();
        List<ContentType> savedTypes = new ArrayList<>();

        for (StrategyItemRequest item : dedupedItems.values()) {
            String typeName = item.name().trim();
            String typeDescription = hasText(item.description()) ? item.description().trim() : typeName + " content";

            ContentType targetType = existingTypes.stream()
                    .filter(t -> !keptTypeIds.contains(t.getId()) && t.getName().trim().equalsIgnoreCase(typeName))
                    .findFirst()
                    .orElseGet(() -> new ContentType(brand, typeName, typeDescription));

            targetType.setName(typeName);
            targetType.setDescription(typeDescription);
            ContentType managedType = contentTypes.save(targetType);
            keptTypeIds.add(managedType.getId());

            Map<String, String> dedupedPillars = new LinkedHashMap<>();
            for (String rawPillar : item.pillars()) {
                String trimmed = rawPillar.trim();
                dedupedPillars.putIfAbsent(trimmed.toLowerCase(Locale.ROOT), trimmed);
            }

            List<ContentPillar> nextPillars = new ArrayList<>();
            for (String pillarName : dedupedPillars.values()) {
                ContentPillar matched = existingPillars.stream()
                        .filter(p -> !keptPillarIds.contains(p.getId())
                                && p.getContentType() != null
                                && p.getContentType().getId().equals(managedType.getId())
                                && p.getName().trim().equalsIgnoreCase(pillarName))
                        .findFirst()
                        .orElseGet(() -> existingPillars.stream()
                                .filter(p -> !keptPillarIds.contains(p.getId())
                                        && p.getContentType() == null
                                        && p.getName().trim().equalsIgnoreCase(pillarName))
                                .findFirst()
                                .orElseGet(() -> new ContentPillar(brand, managedType, pillarName, pillarName + " under " + typeName)));

                matched.setName(pillarName);
                if (!hasText(matched.getDescription())) {
                    matched.setDescription(pillarName + " under " + typeName);
                }
                matched.setContentType(managedType);
                ContentPillar savedPillar = pillars.save(matched);
                keptPillarIds.add(savedPillar.getId());
                nextPillars.add(savedPillar);
            }

            managedType.setPillars(nextPillars);
            savedTypes.add(managedType);
        }

        for (ContentType existingType : existingTypes) {
            if (!keptTypeIds.contains(existingType.getId())) {
                existingType.setPillars(List.of());
                contentTypes.delete(existingType);
            }
        }
        for (ContentPillar existingPillar : existingPillars) {
            if (!keptPillarIds.contains(existingPillar.getId())) {
                existingPillar.setContentType(null);
                pillars.delete(existingPillar);
            }
        }

        contentTypes.flush();
        pillars.flush();

        List<ContentTypeResponse> typeResponses = savedTypes.stream()
                .sorted(Comparator.comparing(ContentType::getName))
                .map(ContentTypeResponse::from)
                .toList();
        List<PillarResponse> pillarResponses = pillars.findAllByBrandIdOrderByName(brandId).stream()
                .map(PillarResponse::from)
                .toList();
        return new StrategyResponse(typeResponses, pillarResponses);
    }

    public List<ChannelResponse> listChannels(UUID brandId) { requireBrand(brandId); return channels.findAllByBrandIdOrderByPlatform(brandId).stream().map(ChannelResponse::from).toList(); }
    public ChannelResponse createChannel(UUID brandId, ChannelRequest req) { return ChannelResponse.from(channels.save(new SocialChannel(requireBrand(brandId), req.platform(), req.handle()))); }
    public ChannelResponse updateChannel(UUID brandId, UUID id, ChannelRequest req) { SocialChannel c=channel(brandId,id); c.setPlatform(req.platform()); c.setHandle(req.handle()); return ChannelResponse.from(c); }
    public void deleteChannel(UUID brandId, UUID id) { channels.delete(channel(brandId,id)); }

    /**
     * Atomically replaces the brand's social channels, keeping existing channel
     * identities (and custom handles when omitted) while deleting removed ones.
     */
    public List<ChannelResponse> replaceChannels(UUID brandId, ReplaceChannelsRequest req) {
        Brand brand = requireBrand(brandId);
        List<SocialChannel> existingChannels = channels.findAllByBrandIdOrderByPlatform(brandId);

        Map<String, ChannelRequest> deduped = new LinkedHashMap<>();
        for (ChannelRequest item : req.channels()) {
            String normalizedHandle = blankToNull(item.handle());
            String key = item.platform().name() + ":" + (normalizedHandle == null ? "" : normalizedHandle.toLowerCase(Locale.ROOT));
            deduped.putIfAbsent(key, new ChannelRequest(item.platform(), normalizedHandle));
        }

        Set<UUID> keptIds = new LinkedHashSet<>();
        List<SocialChannel> toCreate = new ArrayList<>();

        for (ChannelRequest item : deduped.values()) {
            SocialChannel exact = existingChannels.stream()
                    .filter(c -> !keptIds.contains(c.getId())
                            && c.getPlatform() == item.platform()
                            && sameHandle(c.getHandle(), item.handle()))
                    .findFirst()
                    .orElse(null);

            if (exact == null && item.handle() == null && item.platform() != SocialPlatform.OTHER) {
                exact = existingChannels.stream()
                        .filter(c -> !keptIds.contains(c.getId()) && c.getPlatform() == item.platform())
                        .findFirst()
                        .orElse(null);
            }

            if (exact != null) {
                keptIds.add(exact.getId());
            } else {
                toCreate.add(new SocialChannel(brand, item.platform(), item.handle()));
            }
        }

        for (SocialChannel existing : existingChannels) {
            if (!keptIds.contains(existing.getId())) {
                channels.delete(existing);
            }
        }
        channels.flush();
        if (!toCreate.isEmpty()) {
            channels.saveAll(toCreate);
        }

        return channels.findAllByBrandIdOrderByPlatform(brandId).stream().map(ChannelResponse::from).toList();
    }

    public List<TemplateResponse> listTemplates(UUID brandId, UUID channelId) { channel(brandId,channelId); return templates.findAllBySocialChannelIdOrderByName(channelId).stream().map(TemplateResponse::from).toList(); }
    public TemplateResponse createTemplate(UUID brandId, UUID channelId, TemplateRequest req) { return TemplateResponse.from(templates.save(new PostTemplate(channel(brandId,channelId), req.name().trim(), req.description(), req.structure()))); }
    public TemplateResponse updateTemplate(UUID brandId, UUID channelId, UUID id, TemplateRequest req) { PostTemplate t=template(channelId,id); channel(brandId,channelId); t.setName(req.name().trim()); t.setDescription(req.description()); t.setStructure(req.structure()); return TemplateResponse.from(t); }
    public void deleteTemplate(UUID brandId, UUID channelId, UUID id) { channel(brandId,channelId); templates.delete(template(channelId,id)); }

    public List<IdeaResponse> listIdeas(UUID brandId) { requireBrand(brandId); return ideas.findAllByBrandIdOrderByCreatedAtDesc(brandId).stream().map(IdeaResponse::from).toList(); }
    public IdeaResponse createIdea(UUID brandId, IdeaRequest req) {
        Brand brand=requireBrand(brandId);
        BrainstormIdea i=new BrainstormIdea(brand,req.title().trim(),req.body()); if(req.status()!=null)i.setStatus(req.status()); return IdeaResponse.from(ideas.save(i));
    }
    public IdeaResponse updateIdea(UUID brandId, UUID id, IdeaRequest req) {
        BrainstormIdea i=idea(brandId,id); i.setTitle(req.title().trim()); i.setBody(req.body()); if(req.status()!=null)i.setStatus(req.status()); return IdeaResponse.from(i);
    }
    public void deleteIdea(UUID brandId, UUID id) { ideas.delete(idea(brandId,id)); }

    public List<JournalEntryResponse> listJournalEntries(UUID brandId) { requireBrand(brandId); return journalEntries.findAllByBrandIdOrderByOccurredAtDesc(brandId).stream().map(JournalEntryResponse::from).toList(); }
    public JournalEntryResponse createJournalEntry(UUID brandId, JournalEntryRequest request) {
        var entry = new JournalEntry(requireBrand(brandId), request.occurredAt(), request.title(), request.body());
        if (request.source() != null) entry.setSource(request.source());
        return JournalEntryResponse.from(journalEntries.save(entry));
    }

    public JournalEntryResponse updateJournalEntry(UUID brandId, UUID id, JournalEntryRequest request) {
        JournalEntry entry = journalEntry(brandId, id);
        entry.setOccurredAt(request.occurredAt());
        entry.setTitle(request.title());
        entry.setBody(request.body());
        if (request.source() != null) entry.setSource(request.source());
        return JournalEntryResponse.from(entry);
    }

    public void deleteJournalEntry(UUID brandId, UUID id) { journalEntries.delete(journalEntry(brandId,id)); }

    public List<DraftResponse> listDrafts(UUID brandId) { requireBrand(brandId); return drafts.findAllBySocialChannelBrandIdOrderByCreatedAtDesc(brandId).stream().map(DraftResponse::from).toList(); }
    public DraftResponse createDraft(UUID brandId, DraftRequest req) {
        ContentDraft draft=new ContentDraft(channel(brandId,req.channelId()), req.format(), req.title(), req.content());
        draft.setPillars(resolvePillars(brandId,req.pillarIds()));
        draft.setContentTypes(resolveContentTypes(brandId, req.contentTypeIds()));
        draft.setStatus(req.status()); draft.setScheduledFor(req.scheduledFor()); return DraftResponse.from(drafts.save(draft));
    }
    public DraftResponse updateDraft(UUID brandId, UUID id, DraftRequest req) {
        ContentDraft d=draft(brandId,id); d.setSocialChannel(channel(brandId,req.channelId())); d.setPillars(resolvePillars(brandId,req.pillarIds()));
        d.setContentTypes(resolveContentTypes(brandId, req.contentTypeIds()));
        d.setFormat(req.format()); d.setStatus(req.status());
        d.setTitle(req.title()); d.setContent(req.content()); d.setScheduledFor(req.scheduledFor()); return DraftResponse.from(d);
    }
    public void deleteDraft(UUID brandId, UUID id) { drafts.delete(draft(brandId,id)); }

    private Brand requireBrand(UUID id) { return brands.findById(id).orElseThrow(() -> new ApiResourceNotFoundException("Brand")); }
    private ContentPillar pillar(UUID brandId, UUID id) { return pillars.findByIdAndBrandId(id,brandId).orElseThrow(() -> new ApiResourceNotFoundException("Content pillar")); }
    private ContentType contentType(UUID brandId, UUID id) { return contentTypes.findByIdAndBrandId(id, brandId).orElseThrow(() -> new ApiResourceNotFoundException("Content type")); }
    private SocialChannel channel(UUID brandId, UUID id) { return channels.findByIdAndBrandId(id,brandId).orElseThrow(() -> new ApiResourceNotFoundException("Social channel")); }
    private PostTemplate template(UUID channelId, UUID id) { return templates.findByIdAndSocialChannelId(id,channelId).orElseThrow(() -> new ApiResourceNotFoundException("Post template")); }
    private BrainstormIdea idea(UUID brandId, UUID id) { return ideas.findByIdAndBrandId(id,brandId).orElseThrow(() -> new ApiResourceNotFoundException("Idea")); }
    private JournalEntry journalEntry(UUID brandId, UUID id) { return journalEntries.findByIdAndBrandId(id,brandId).orElseThrow(() -> new ApiResourceNotFoundException("Journal entry")); }
    private ContentDraft draft(UUID brandId, UUID id) { return drafts.findByIdAndSocialChannelBrandId(id,brandId).orElseThrow(() -> new ApiResourceNotFoundException("Content draft")); }
    private Set<ContentPillar> resolvePillars(UUID brandId, Collection<UUID> pillarIds) {
        Set<ContentPillar> result=new LinkedHashSet<>();
        if (pillarIds!=null) for (UUID pillarId:pillarIds) result.add(pillar(brandId,pillarId));
        return result;
    }
    private Set<ContentType> resolveContentTypes(UUID brandId, Collection<UUID> contentTypeIds) {
        Set<ContentType> result=new LinkedHashSet<>();
        if (contentTypeIds!=null) for (UUID contentTypeId:contentTypeIds) result.add(contentType(brandId, contentTypeId));
        return result;
    }
    private Set<ContentPillar> resolvePillarsForType(UUID brandId, Collection<UUID> pillarIds, ContentType targetType) {
        Set<ContentPillar> result=resolvePillars(brandId, pillarIds);
        for (ContentPillar pillar : result) {
            ContentType currentType=pillar.getContentType();
            if (currentType != null && !currentType.getId().equals(targetType.getId())) {
                throw new PillarAlreadyAssignedException();
            }
        }
        return result;
    }
    private static boolean hasText(String value) { return value != null && !value.isBlank(); }
    private static String blankToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
    private static boolean sameHandle(String a, String b) {
        String na = blankToNull(a);
        String nb = blankToNull(b);
        return na == null ? nb == null : nb != null && na.equalsIgnoreCase(nb);
    }
}
