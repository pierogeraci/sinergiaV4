package it.csa.sinergia.engine.domain.service;

import com.mongodb.client.result.UpdateResult;
import it.csa.sinergia.engine.application.inputport.ProfileManagementInterface;
import it.csa.sinergia.engine.application.inputport.SinergiaEntityUseCase;
import it.csa.sinergia.engine.application.inputport.SinergiaSDKUseCase;
import it.csa.sinergia.engine.domain.exception.BusinessRuleViolationException;
import it.csa.sinergia.engine.domain.model.Item;
import it.csa.sinergia.engine.domain.model.Multilingual;
import it.csa.sinergia.engine.domain.model.SinergiaProfileModel;
import it.csa.sinergia.engine.infrastructure.mapper.SearchCriteriaMapper;
import it.csa.sinergia.engine.infrastructure.persistence.MongoDbAdapter;
import it.csa.sinergia.engine.infrastructure.persistence.MongoDbFileManagementAdapter;
import it.csa.sinergia.engine.infrastructure.persistence.entity.ItemDocument;
import it.csa.sinergia.engine.infrastructure.rest.data.request.admin.ItemDTO;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;

import static it.csa.sinergia.engine.domain.utils.ConstEntityProperty.*;
import static it.csa.sinergia.engine.domain.utils.ConstResponse.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Pure Mockito unit tests for asset lock ownership semantics in {@link AssetService}.
 *
 * <p>These tests do NOT require Testcontainers, Docker, or MongoDB. They exercise the
 * three logical layers of lock ownership:</p>
 * <ol>
 *   <li>{@code setItemAsset} — owner annotation and {@code myProfile} flag</li>
 *   <li>{@code lockVersionableAsset} — acquisition guard and idempotency</li>
 *   <li>{@code unlockVersionableAsset} — release guard</li>
 * </ol>
 *
 * <p><strong>Why these tests exist</strong><br>
 * The existing {@link AssetServiceTest} depends on Testcontainers (privileged Docker mounts)
 * and therefore cannot run in the Replit container. This file reproduces the ownership and
 * conflict scenarios as fast, dependency-free unit tests that pass in every environment.</p>
 */
@SuppressWarnings("unchecked")
class AssetLockOwnershipTest {

    private static final String TENANT         = "testTenant";
    private static final String COLLECTION     = "TestEntityInstances";
    private static final String OWNER_PROFILE  = new ObjectId().toHexString();
    private static final String OTHER_PROFILE  = new ObjectId().toHexString();
    private static final String ITEM_ID        = new ObjectId().toHexString();

    /* ─── SUT ─────────────────────────────────────────────────────────────── */

    private AssetService assetService;

    /* ─── Mocks ───────────────────────────────────────────────────────────── */

    private SinergiaSDKUseCase             sinergiaSDKUseCase;
    private MongoDbAdapter<ItemDocument> mongoDbAdapter;
    private ProfileManagementInterface profileManagementInterface;

    /* ─── Setup ───────────────────────────────────────────────────────────── */

    @BeforeEach
    void setUp() {
        MongoDbFileManagementAdapter mongoDbFileManagementAdapter = mock(MongoDbFileManagementAdapter.class);
        FileService                  fileService                  = mock(FileService.class);
        mongoDbAdapter               = mock(MongoDbAdapter.class);
        sinergiaSDKUseCase               = mock(SinergiaSDKUseCase.class);
        SinergiaEntityUseCase            sinergiaEntityUseCase            = mock(SinergiaEntityUseCase.class);
        SearchCriteriaMapper         searchCriteriaMapper         = mock(SearchCriteriaMapper.class);
        profileManagementInterface   = mock(ProfileManagementInterface.class);

        assetService = new AssetService(
                mongoDbFileManagementAdapter,
                fileService,
                mongoDbAdapter,
                sinergiaSDKUseCase,
                sinergiaEntityUseCase,
                searchCriteriaMapper,
                profileManagementInterface
        );

        // Inject @Value field that Lombok cannot set through the constructor
        ReflectionTestUtils.setField(assetService, "contentTypes", "application/pdf,image/jpeg,image/png");

        // Default profile stub: resolves any profile id to a minimal SinergiaProfileModel
        when(profileManagementInterface.getProfileById(anyString(), anyString()))
                .thenAnswer(inv -> {
                    String profileId = inv.getArgument(0);
                    SinergiaProfileModel p = new SinergiaProfileModel();
                    p.setId(new ObjectId());
                    p.setLabel(profileId);
                    return p;
                });
    }

    /* ─── Helper factories ────────────────────────────────────────────────── */

    /**
     * Builds a minimal {@link Item} whose {@code data} map reflects the given lock state.
     * The item is NOT persisted; it is returned directly by the {@code sinergiaSDKUseCase} stub.
     */
    private Item buildItem(boolean locked, String lockOwnerProfileId) {
        ItemDTO dto = new ItemDTO();
        dto.getData().put(PROPERTY_LOCKED, locked);
        if (lockOwnerProfileId != null) {
            dto.getData().put(PROPERTY_LOCK_OWNER_PROFILE_ID, lockOwnerProfileId);
        }
        Item item = new Item();
        item.setId(new ObjectId(ITEM_ID));
        item.setItemDTO(dto);
        return item;
    }

    /**
     * Configures the {@code sinergiaSDKUseCase} stub so that {@code getItemById} returns
     * the given item, matching any {@link ObjectId} / collection / tenant.
     */
    private void stubGetItem(Item item) {
        when(sinergiaSDKUseCase.getItemById(any(ObjectId.class), anyString(), anyString()))
                .thenReturn(item);
    }

    /**
     * Builds a minimal asset map that {@link AssetService#setItemAsset} can process.
     */
    private LinkedHashMap<String, Object> buildAssetMap() {
        LinkedHashMap<String, Object> asset = new LinkedHashMap<>();
        asset.put("jcrUUID", new ObjectId().toHexString());
        asset.put(PROPERTY_ENTITY_NAME, "testAsset");
        asset.put(PROPERTY_ENTITY_LABEL_MULTILINGUAL, new Multilingual("Test Asset"));
        asset.put(RESOURCES, new LinkedHashMap<String, Object>());
        return asset;
    }

    /* ══════════════════════════════════════════════════════════════════════
     *  1. setItemAsset — owner annotation and myProfile flag
     * ══════════════════════════════════════════════════════════════════════ */

    @Test
    @DisplayName("Unlocked item: setItemAsset exposes no owner field")
    void setItemAsset_noLockOwner_ownerFieldAbsent() {
        LinkedHashMap<String, Object> result = assetService.setItemAsset(
                buildAssetMap(),
                List.of(),
                TENANT,
                null,           // no lock owner
                OWNER_PROFILE
        );

        assertThat(result).doesNotContainKey(PROPERTY_OWNER);
    }

    @Test
    @DisplayName("Lock owner views own asset: myProfile is true")
    void setItemAsset_lockOwnerViewsOwn_myProfileTrue() {
        LinkedHashMap<String, Object> result = assetService.setItemAsset(
                buildAssetMap(),
                List.of(),
                TENANT,
                OWNER_PROFILE,  // lock owner
                OWNER_PROFILE   // same as current
        );

        assertThat(result).containsKey(PROPERTY_OWNER);
        LinkedHashMap<String, Object> owner = (LinkedHashMap<String, Object>) result.get(PROPERTY_OWNER);
        assertThat(owner.get(MY_PROFILE)).isEqualTo(Boolean.TRUE);
    }

    @Test
    @DisplayName("Non-owner views locked asset: myProfile is false")
    void setItemAsset_nonOwnerViewsLocked_myProfileFalse() {
        LinkedHashMap<String, Object> result = assetService.setItemAsset(
                buildAssetMap(),
                List.of(),
                TENANT,
                OWNER_PROFILE,  // lock owner
                OTHER_PROFILE   // different profile
        );

        assertThat(result).containsKey(PROPERTY_OWNER);
        LinkedHashMap<String, Object> owner = (LinkedHashMap<String, Object>) result.get(PROPERTY_OWNER);
        assertThat(owner.get(MY_PROFILE)).isEqualTo(Boolean.FALSE);
    }

    /* ══════════════════════════════════════════════════════════════════════
     *  2. lockVersionableAsset — acquisition guard
     * ══════════════════════════════════════════════════════════════════════ */

    @Test
    @DisplayName("Lock unlocked item: returns true and calls updateAssetLock once")
    void lockVersionableAsset_unlocked_returnsTrue() {
        stubGetItem(buildItem(false, null));

        UpdateResult okResult = mock(UpdateResult.class);
        when(okResult.getModifiedCount()).thenReturn(1L);
        when(mongoDbAdapter.updateAssetLock(any(), anyBoolean(), anyString(), anyString(), anyString()))
                .thenReturn(okResult);

        Boolean result = assetService.lockVersionableAsset(ITEM_ID, COLLECTION, TENANT, OWNER_PROFILE);

        assertThat(result).isTrue();
        verify(mongoDbAdapter, times(1))
                .updateAssetLock(any(), eq(true), eq(OWNER_PROFILE), eq(TENANT), eq(COLLECTION));
    }

    @Test
    @DisplayName("Re-lock by same owner is idempotent: returns true without calling updateAssetLock")
    void lockVersionableAsset_alreadyOwnedBySameProfile_idempotent() {
        stubGetItem(buildItem(true, OWNER_PROFILE));

        Boolean result = assetService.lockVersionableAsset(ITEM_ID, COLLECTION, TENANT, OWNER_PROFILE);

        assertThat(result).isTrue();
        // No DB write should happen — the lock is already held by the same profile
        verify(mongoDbAdapter, never())
                .updateAssetLock(any(), anyBoolean(), anyString(), anyString(), anyString());
    }

    @Test
    @DisplayName("Lock item already held by another profile: throws BusinessRuleViolationException")
    void lockVersionableAsset_lockedByAnotherProfile_throws() {
        stubGetItem(buildItem(true, OWNER_PROFILE));

        assertThatThrownBy(() ->
                assetService.lockVersionableAsset(ITEM_ID, COLLECTION, TENANT, OTHER_PROFILE)
        ).isInstanceOf(BusinessRuleViolationException.class)
         .hasMessageContaining("another profile");

        // The attempted takeover must never reach the database
        verify(mongoDbAdapter, never())
                .updateAssetLock(any(), anyBoolean(), anyString(), anyString(), anyString());
    }

    @Test
    @DisplayName("updateAssetLock modifies 0 documents: throws, never returns false")
    void lockVersionableAsset_dbWriteModifiesNothing_throws() {
        stubGetItem(buildItem(false, null));

        UpdateResult zeroResult = mock(UpdateResult.class);
        when(zeroResult.getModifiedCount()).thenReturn(0L);
        when(mongoDbAdapter.updateAssetLock(any(), anyBoolean(), anyString(), anyString(), anyString()))
                .thenReturn(zeroResult);

        // A no-op update must be treated as a failure, not silently returned as false
        assertThatThrownBy(() ->
                assetService.lockVersionableAsset(ITEM_ID, COLLECTION, TENANT, OWNER_PROFILE)
        ).isInstanceOf(BusinessRuleViolationException.class);
    }

    @Test
    @DisplayName("updateAssetLock returns null result: throws, never returns false")
    void lockVersionableAsset_dbWriteReturnsNull_throws() {
        stubGetItem(buildItem(false, null));

        when(mongoDbAdapter.updateAssetLock(any(), anyBoolean(), anyString(), anyString(), anyString()))
                .thenReturn(null);

        assertThatThrownBy(() ->
                assetService.lockVersionableAsset(ITEM_ID, COLLECTION, TENANT, OWNER_PROFILE)
        ).isInstanceOf(BusinessRuleViolationException.class);
    }

    /* ══════════════════════════════════════════════════════════════════════
     *  3. unlockVersionableAsset — release guard
     * ══════════════════════════════════════════════════════════════════════ */

    @Test
    @DisplayName("Unlock own lock: returns true and calls updateAssetLock once")
    void unlockVersionableAsset_ownLock_returnsTrue() {
        stubGetItem(buildItem(true, OWNER_PROFILE));

        UpdateResult okResult = mock(UpdateResult.class);
        when(okResult.getModifiedCount()).thenReturn(1L);
        when(mongoDbAdapter.updateAssetLock(any(), anyBoolean(), anyString(), anyString(), anyString()))
                .thenReturn(okResult);

        Boolean result = assetService.unlockVersionableAsset(ITEM_ID, COLLECTION, TENANT, OWNER_PROFILE);

        assertThat(result).isTrue();
        verify(mongoDbAdapter, times(1))
                .updateAssetLock(any(), eq(false), eq(OWNER_PROFILE), eq(TENANT), eq(COLLECTION));
    }

    @Test
    @DisplayName("Unlock item not locked: throws BusinessRuleViolationException")
    void unlockVersionableAsset_notLocked_throws() {
        stubGetItem(buildItem(false, null));

        assertThatThrownBy(() ->
                assetService.unlockVersionableAsset(ITEM_ID, COLLECTION, TENANT, OWNER_PROFILE)
        ).isInstanceOf(BusinessRuleViolationException.class)
         .hasMessageContaining("not locked");

        verify(mongoDbAdapter, never())
                .updateAssetLock(any(), anyBoolean(), anyString(), anyString(), anyString());
    }

    @Test
    @DisplayName("Second profile cannot release another profile's lock: throws BusinessRuleViolationException")
    void unlockVersionableAsset_lockedByAnotherProfile_throws() {
        stubGetItem(buildItem(true, OWNER_PROFILE));

        assertThatThrownBy(() ->
                assetService.unlockVersionableAsset(ITEM_ID, COLLECTION, TENANT, OTHER_PROFILE)
        ).isInstanceOf(BusinessRuleViolationException.class)
         .hasMessageContaining("another profile");

        // The hijack attempt must never reach the database
        verify(mongoDbAdapter, never())
                .updateAssetLock(any(), anyBoolean(), anyString(), anyString(), anyString());
    }

    @Test
    @DisplayName("Unlock db write modifies 0 documents: throws, never returns false")
    void unlockVersionableAsset_dbWriteModifiesNothing_throws() {
        stubGetItem(buildItem(true, OWNER_PROFILE));

        UpdateResult zeroResult = mock(UpdateResult.class);
        when(zeroResult.getModifiedCount()).thenReturn(0L);
        when(mongoDbAdapter.updateAssetLock(any(), anyBoolean(), anyString(), anyString(), anyString()))
                .thenReturn(zeroResult);

        assertThatThrownBy(() ->
                assetService.unlockVersionableAsset(ITEM_ID, COLLECTION, TENANT, OWNER_PROFILE)
        ).isInstanceOf(BusinessRuleViolationException.class);
    }
}
