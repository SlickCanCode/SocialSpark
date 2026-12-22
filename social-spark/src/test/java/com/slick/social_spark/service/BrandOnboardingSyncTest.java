package com.slick.social_spark.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.slick.social_spark.api.auth.RegisterRequest;
import com.slick.social_spark.api.workspace.WorkspaceDtos.*;
import com.slick.social_spark.model.SocialPlatform;
import com.slick.social_spark.repository.ContentPillarRepository;
import com.slick.social_spark.repository.ContentTypeRepository;
import com.slick.social_spark.repository.SocialChannelRepository;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("dev")
@Transactional
class BrandOnboardingSyncTest {

    @Autowired private AuthService authService;
    @Autowired private BrandWorkspaceService workspaceService;
    @Autowired private ContentTypeRepository contentTypes;
    @Autowired private ContentPillarRepository pillars;
    @Autowired private SocialChannelRepository channels;

    @Test
    void replaceStrategyCreatesUpdatesAndDeletesAtomically() {
        UUID brandId = authService.register(
                new RegisterRequest("Ada's Bakehouse", "ada-strategy@example.com", "strong-password-123"))
                .authentication().brandId();

        StrategyResponse initial = workspaceService.replaceStrategy(brandId, new ReplaceStrategyRequest(List.of(
                new StrategyItemRequest("Educational", null, List.of("How-tos", "Tips")),
                new StrategyItemRequest("Storytelling", null, List.of("Tips", "My journey"))
        )));

        assertThat(initial.contentTypes()).hasSize(2);
        assertThat(initial.pillars()).hasSize(4);

        UUID educationalId = initial.contentTypes().stream()
                .filter(ct -> ct.name().equals("Educational"))
                .findFirst().orElseThrow().id();
        UUID howTosId = initial.pillars().stream()
                .filter(p -> p.name().equals("How-tos"))
                .findFirst().orElseThrow().id();

        // Simulate user hitting Back: keeps Educational (removes Tips, adds Myths), removes Storytelling
        StrategyResponse updated = workspaceService.replaceStrategy(brandId, new ReplaceStrategyRequest(List.of(
                new StrategyItemRequest("Educational", null, List.of("How-tos", "Myths busted")),
                new StrategyItemRequest("educational", null, List.of("how-tos")) // case-insensitive duplicate ignored
        )));

        assertThat(updated.contentTypes()).hasSize(1);
        assertThat(updated.contentTypes().getFirst().id()).isEqualTo(educationalId);
        assertThat(updated.pillars()).extracting(PillarResponse::name)
                .containsExactlyInAnyOrder("How-tos", "Myths busted");
        assertThat(updated.pillars().stream().filter(p -> p.name().equals("How-tos")).findFirst().orElseThrow().id())
                .isEqualTo(howTosId);

        assertThat(contentTypes.findAllByBrandIdOrderByName(brandId)).hasSize(1);
        assertThat(pillars.findAllByBrandIdOrderByName(brandId)).hasSize(2);
    }

    @Test
    void replaceChannelsPreservesHandlesSupportsMultipleOtherAndDeletesRemoved() {
        UUID brandId = authService.register(
                new RegisterRequest("Ada's Bakehouse", "ada-channels@example.com", "strong-password-123"))
                .authentication().brandId();

        ChannelResponse instagram = workspaceService.createChannel(
                brandId, new ChannelRequest(SocialPlatform.INSTAGRAM, "@adasbakehouse"));

        List<ChannelResponse> firstSync = workspaceService.replaceChannels(brandId, new ReplaceChannelsRequest(List.of(
                new ChannelRequest(SocialPlatform.INSTAGRAM, null),
                new ChannelRequest(SocialPlatform.OTHER, "Substack"),
                new ChannelRequest(SocialPlatform.OTHER, "Snapchat"),
                new ChannelRequest(SocialPlatform.OTHER, "substack") // duplicate ignored
        )));

        assertThat(firstSync).hasSize(3);
        assertThat(firstSync).anySatisfy(ch -> {
            assertThat(ch.id()).isEqualTo(instagram.id());
            assertThat(ch.platform()).isEqualTo(SocialPlatform.INSTAGRAM);
            assertThat(ch.handle()).isEqualTo("@adasbakehouse");
        });
        assertThat(firstSync).extracting(ChannelResponse::handle)
                .containsExactlyInAnyOrder("@adasbakehouse", "Substack", "Snapchat");

        // Simulate user hitting Back and unchecking Snapchat
        List<ChannelResponse> secondSync = workspaceService.replaceChannels(brandId, new ReplaceChannelsRequest(List.of(
                new ChannelRequest(SocialPlatform.INSTAGRAM, null),
                new ChannelRequest(SocialPlatform.OTHER, "Substack")
        )));

        assertThat(secondSync).hasSize(2);
        assertThat(channels.findAllByBrandIdOrderByPlatform(brandId))
                .extracting(c -> c.getHandle())
                .containsExactlyInAnyOrder("@adasbakehouse", "Substack");
    }
}
