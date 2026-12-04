package org.aussiebox.starexpress.client.gui.screen;

import dev.doctor4t.wathe.api.Faction;
import dev.doctor4t.wathe.api.Role;
import dev.doctor4t.wathe.api.WatheRoles;
import dev.doctor4t.wathe.cca.GameWorldComponent;
import dev.doctor4t.wathe.game.GameFunctions;
import io.wispforest.owo.ui.base.BaseOwoScreen;
import io.wispforest.owo.ui.component.ButtonComponent;
import io.wispforest.owo.ui.component.Components;
import io.wispforest.owo.ui.component.LabelComponent;
import io.wispforest.owo.ui.container.CollapsibleContainer;
import io.wispforest.owo.ui.container.Containers;
import io.wispforest.owo.ui.container.FlowLayout;
import io.wispforest.owo.ui.container.ScrollContainer;
import io.wispforest.owo.ui.core.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.player.Player;
import org.agmas.harpymodloader.component.WorldModifierComponent;
import org.agmas.harpymodloader.modifiers.HMLModifiers;
import org.agmas.harpymodloader.modifiers.Modifier;
import org.agmas.noellesroles.roles.avaricious.AvariciousConstants;
import org.agmas.noellesroles.modifiers.allergic.AllergicConstants;
import org.agmas.noellesroles.roles.muzzler.MuzzlerConstants;
import org.agmas.noellesroles.roles.professor.ProfessorConstants;
import org.agmas.noellesroles.roles.necromancer.NecromancerConstants;
import org.agmas.noellesroles.roles.pikachu.PikachuConstants;
import org.agmas.noellesroles.roles.detective.DetectiveConstants;
import org.agmas.noellesroles.roles.prophet.ProphetConstants;
import org.agmas.noellesroles.roles.starstruck.StarstruckConstants;
import org.aussiebox.starexpress.StarryExpress;
import org.aussiebox.starexpress.util.RoleInfo;
import org.aussiebox.starexpress.util.RoleInfo.GuidebookEntry;
import org.aussiebox.starexpress.util.RoleInfo.RoleType;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

public class GuidebookScreen extends BaseOwoScreen<FlowLayout> {
    @Override
    protected @NotNull OwoUIAdapter<FlowLayout> createAdapter() {
        return OwoUIAdapter.create(this, Containers::horizontalFlow);
    }

    public Map<String, RoleInfo> roleInfo = new TreeMap<>();
    public Map<String, RoleInfo> getRoleInfo() {

        for (Role role : WatheRoles.ROLES) {
            if (!Language.getInstance().has("guidebook.role." + role.identifier())) continue;
            GuidebookEntry entry = getGuidebookEntry(role);
            roleInfo.putIfAbsent(String.valueOf(role.identifier()), new RoleInfo(role.identifier().getNamespace(), RoleType.ROLE, role.color(), entry));
        }

        for (Modifier mod : HMLModifiers.MODIFIERS) {
            if (!Language.getInstance().has("guidebook.role." + mod.identifier())) continue;
            roleInfo.putIfAbsent(String.valueOf(mod.identifier()), new RoleInfo(mod.identifier().getNamespace(), RoleType.MODIFIER, mod.color(), GuidebookEntry.NONE));
        }

        return roleInfo;
    }

    /**
     * 将 Wathe 公开的正式阵营转换成指南书左侧的展示分类。
     *
     * <p>旧版指南书通过 isInnocent/canUseKiller 两个历史布尔值推断阵营，
     * 但原版义警和扩展义警都与普通平民共享同一组旧布尔值，因此必然会被误放进平民列表。
     * 这里改为读取 Role#getFaction()：扩展只要通过 registerVigilanteRole(...) 或其它正式接口
     * 显式注册为 VIGILANTE，就会自动进入义警分类，不需要在 StarryExpress 内逐个硬编码职业 ID。</p>
     */
    private static GuidebookEntry getGuidebookEntry(Role role) {
        Faction faction = role.getFaction();
        return switch (faction) {
            case CIVILIAN -> GuidebookEntry.GOOD;
            case VIGILANTE -> GuidebookEntry.VIGILANTE;
            case NEUTRAL -> GuidebookEntry.NEUTRAL;
            case KILLER -> GuidebookEntry.EVIL;
        };
    }

    public Map<String, String> roleCreators = new HashMap<>();
    public Map<String, String> getRoleCreators() {

        if (FabricLoader.getInstance().isModLoaded("noellesroles")) {
            roleCreators.putIfAbsent("noellesroles:avaricious", "Sonicdude");
        }

        return roleCreators;
    }

    public Map<String, ButtonComponent> roleButtons = new TreeMap<>();

    private String displayedEntry;
    private ButtonComponent displayedEntryButton;

    private final ScrollContainer<FlowLayout> roleButtonList = Containers.verticalScroll(Sizing.expand(40), Sizing.expand(), Containers.verticalFlow(Sizing.content(), Sizing.content())).scrollbar(ScrollContainer.Scrollbar.flat(Color.WHITE)).scrollbarThiccness(1).scrollStep(12);
    private ScrollContainer<FlowLayout> currentRoleButtonList;

    private final ScrollContainer<FlowLayout> quickTravelList = Containers.verticalScroll(Sizing.expand(40), Sizing.expand(10), Containers.verticalFlow(Sizing.content(), Sizing.content())).scrollbar(ScrollContainer.Scrollbar.flat(Color.WHITE)).scrollbarThiccness(1).scrollStep(12);
    private ScrollContainer<FlowLayout> currentQuickTravelList;

    private final FlowLayout informationFlow = Containers.verticalFlow(Sizing.expand(), Sizing.fill());
    private FlowLayout currentInformationFlow;

    @Override
    protected void build(FlowLayout root) {
        getRoleInfo();
        getRoleCreators();

        setRoleButtonList(roleButtonList);
        setInformationFlow(informationFlow);

        root.surface(Surface.VANILLA_TRANSLUCENT);
        root.child(Containers.verticalFlow(Sizing.content(), Sizing.content())
                .child(getRoleButtonList().id("role_button_list"))
                .padding(Insets.of(10))
                .id("role_buttons"));
        root.child(getInformationFlow().padding(Insets.of(10)));

        /// OPEN CURRENT ROLE IF POSSIBLE

        Player player = Minecraft.getInstance().player;
        GameWorldComponent game = GameWorldComponent.KEY.get(player.level());

        if (!game.isRunning()) return;
        if (!GameFunctions.isPlayerAliveAndSurvival(player)) return;
        String roleID = game.getRole(player).identifier().toString();
        if (!roleInfo.containsKey(roleID)) return;

        setQuickTravelList(quickTravelList);
        root.childById(FlowLayout.class, "role_buttons")
                .child(Components.box(Sizing.fill(38), Sizing.fixed(1)).color(Color.ofArgb(0x33FFFFFF)).margins(Insets.of(4, 0, 10, 10)))
                .child(getQuickTravelList());
        this.currentRoleButtonList.verticalSizing(Sizing.expand(90));

        openToEntry(roleID);
    }

    public FlowLayout getInformationFlow() {
        return this.currentInformationFlow;
    }

    public void setInformationFlow(FlowLayout layout) {
        this.currentInformationFlow = layout;
        this.currentInformationFlow.clearChildren();

        ScrollContainer<FlowLayout> roleDescription = Containers.verticalScroll(Sizing.fill(), Sizing.fill(), Containers.verticalFlow(Sizing.content(), Sizing.content())).scrollbar(ScrollContainer.Scrollbar.flat(Color.WHITE)).scrollbarThiccness(1).scrollStep(8);
        FlowLayout scrollLayout = (FlowLayout) roleDescription.children().getFirst();
        scrollLayout.clearChildren();
        scrollLayout.child(Components.label(Component.empty()).horizontalTextAlignment(HorizontalAlignment.LEFT).sizing(Sizing.fill(), Sizing.content()).id("role_description"));
        scrollLayout.child(Components.box(Sizing.fill(), Sizing.fixed(80)).color(Color.ofArgb(0x00000000)));

        this.currentInformationFlow.child(Components.label(Component.empty().withStyle(Style.EMPTY.withFont(StarryExpress.id("guidebook_heading")))).lineHeight(18).horizontalTextAlignment(HorizontalAlignment.LEFT).sizing(Sizing.fill(), Sizing.content()).margins(Insets.bottom(3)).id("role_name")).padding(Insets.horizontal(10));
        this.currentInformationFlow.child(Components.label(Component.empty()).horizontalTextAlignment(HorizontalAlignment.LEFT).sizing(Sizing.fill(), Sizing.content()).margins(Insets.bottom(3)).id("role_title")).padding(Insets.horizontal(10));
        this.currentInformationFlow.child(Components.label(Component.empty()).horizontalTextAlignment(HorizontalAlignment.LEFT).sizing(Sizing.fill(), Sizing.content()).margins(Insets.bottom(10)).id("role_credits")).padding(Insets.horizontal(10));
        this.currentInformationFlow.child(roleDescription).padding(Insets.horizontal(10)).id("role_description_container");
    }

    public ScrollContainer<FlowLayout> getRoleButtonList() {
        return this.currentRoleButtonList;
    }

    public void setRoleButtonList(ScrollContainer<FlowLayout> container) {
        this.currentRoleButtonList = container;
        FlowLayout layout = (FlowLayout) this.currentRoleButtonList.children().getFirst();
        layout.clearChildren();
        roleButtons.clear();

        CollapsibleContainer rolesContainer = Containers.collapsible(Sizing.fill(), Sizing.content(), Component.translatable("guidebook.category.roles"), true);
            CollapsibleContainer goodRolesContainer = Containers.collapsible(Sizing.fill(), Sizing.content(), Component.translatable("guidebook.category.roles.good"), false);
            CollapsibleContainer vigilanteRolesContainer = Containers.collapsible(Sizing.fill(), Sizing.content(), Component.translatable("guidebook.category.roles.vigilante"), false);
            CollapsibleContainer neutralRolesContainer = Containers.collapsible(Sizing.fill(), Sizing.content(), Component.translatable("guidebook.category.roles.neutral"), false);
            CollapsibleContainer evilRolesContainer = Containers.collapsible(Sizing.fill(), Sizing.content(), Component.translatable("guidebook.category.roles.evil"), false);
        CollapsibleContainer modifiersContainer = Containers.collapsible(Sizing.fill(), Sizing.content(), Component.translatable("guidebook.category.modifiers"), false);

        for (String roleID : roleInfo.keySet()) {
            RoleInfo roleData = roleInfo.get(roleID);

            ButtonComponent button = Components.button(
                            Component.translatable("guidebook.role." + roleID).withColor(0xFFFFFF).append("                                                                                         "),
                            buttonComponent -> setDisplayedEntry(roleID)
            ).renderer(ButtonComponent.Renderer.texture(StarryExpress.id("textures/empty.png"), 0, 0, 1, 1));

            if (roleData.type() == RoleType.ROLE) {
                if (roleData.guidebookEntry() == GuidebookEntry.GOOD) {
                    goodRolesContainer.child(button.sizing(Sizing.content(), Sizing.content()).id(roleID));
                }
                if (roleData.guidebookEntry() == GuidebookEntry.VIGILANTE) {
                    // 所有显式注册到 Wathe 义警阵营的职业统一进入该列表，避免针对扩展职业写死 ID。
                    vigilanteRolesContainer.child(button.sizing(Sizing.content(), Sizing.content()).id(roleID));
                }
                if (roleData.guidebookEntry() == GuidebookEntry.NEUTRAL) {
                    neutralRolesContainer.child(button.sizing(Sizing.content(), Sizing.content()).id(roleID));
                }
                if (roleData.guidebookEntry() == GuidebookEntry.EVIL) {
                    evilRolesContainer.child(button.sizing(Sizing.content(), Sizing.content()).id(roleID));
                }
            } else if (roleData.type() == RoleType.MODIFIER) {
                modifiersContainer.child(button.sizing(Sizing.content(), Sizing.content()).id(roleID));
            }

            roleButtons.putIfAbsent(roleID, button);
        }

        FlowLayout rolesLayout = Containers.verticalFlow(Sizing.content(), Sizing.content());
        rolesLayout.child(goodRolesContainer.id("category.roles.good"));
        // 阵营顺序固定为平民、义警、中立、杀手，使好人侧相邻，同时让义警不再混入平民列表。
        rolesLayout.child(vigilanteRolesContainer.id("category.roles.vigilante"));
        rolesLayout.child(neutralRolesContainer.id("category.roles.neutral"));
        rolesLayout.child(evilRolesContainer.id("category.roles.evil"));

        rolesContainer.child(rolesLayout.id("category.roles-layout"));

        layout.child(rolesContainer.id("category.roles"));
        layout.child(modifiersContainer.id("category.modifiers"));
        layout.child(Components.box(Sizing.fill(), Sizing.fixed(20)).color(Color.ofArgb(0x00000000)));
    }

    public ScrollContainer<FlowLayout> getQuickTravelList() {
        return this.currentQuickTravelList;
    }

    public void setQuickTravelList(ScrollContainer<FlowLayout> container) {
        this.currentQuickTravelList = container;
        FlowLayout layout = (FlowLayout) this.currentQuickTravelList.children().getFirst();
        layout.clearChildren();

        Player player = Minecraft.getInstance().player;
        GameWorldComponent world = GameWorldComponent.KEY.get(player.level());
        WorldModifierComponent mod = WorldModifierComponent.KEY.get(player.level());

        CollapsibleContainer modifierContainer = Containers.collapsible(Sizing.expand(40), Sizing.content(), Component.translatable("guidebook.category.modifiers"), true);

        for (Modifier modifier : mod.getModifiers(player)) {
            String modID = modifier.identifier.toString();
            if (!roleInfo.containsKey(modID)) continue;

            ButtonComponent button = Components.button(
                    Component.translatable("guidebook.role." + modID).withColor(0xFFFFFF).append("                                                                                         "),
                    buttonComponent -> openToEntry(modID)
            ).renderer(ButtonComponent.Renderer.texture(StarryExpress.id("textures/empty.png"), 0, 0, 1, 1));

            modifierContainer.child(button.sizing(Sizing.content(), Sizing.content()).id("quick_travel." + modID));
        }

        String roleID = world.getRole(player).identifier().toString();
        ButtonComponent button = Components.button(
                Component.translatable("guidebook.role." + roleID).withColor(0xFFFFFF).append("                                                                                         "),
                buttonComponent -> openToEntry(roleID)
        ).renderer(ButtonComponent.Renderer.texture(StarryExpress.id("textures/empty.png"), 0, 0, 1, 1));

        CollapsibleContainer quickTravelContainer = Containers.collapsible(Sizing.expand(), Sizing.content(), Component.translatable("guidebook.category.quick_travel"), false);

        if (roleInfo.containsKey(roleID)) quickTravelContainer.child(button.sizing(Sizing.content(), Sizing.content()).id("quick_travel." + roleID));
        quickTravelContainer.child(modifierContainer);
        quickTravelContainer.id("quick_travel_container");

        this.currentQuickTravelList.child(quickTravelContainer);
    }

    public void setDisplayedEntry(String roleID) {
        this.displayedEntry = roleID;
        if (this.displayedEntryButton != null) {
            ButtonComponent oldButton = this.displayedEntryButton;
            oldButton.setMessage(oldButton.getMessage().copy().withColor(0xFFFFFF));
        }

        ButtonComponent newButton = roleButtons.get(roleID);
        newButton.setMessage(newButton.getMessage().copy().withColor(roleInfo.get(roleID).color()));

        LabelComponent roleName = this.currentInformationFlow.childById(LabelComponent.class, "role_name");
        LabelComponent roleTitle = this.currentInformationFlow.childById(LabelComponent.class, "role_title");
        LabelComponent roleCredits = this.currentInformationFlow.childById(LabelComponent.class, "role_credits");
        LabelComponent roleDescription = this.currentInformationFlow.childById(LabelComponent.class, "role_description");
        roleName.text(Component.translatable("guidebook.role." + roleID).withColor(roleInfo.get(roleID).color()).withStyle(Style.EMPTY.withFont(StarryExpress.id("guidebook_heading"))));
        roleTitle.text(Component.literal("- ").append(Component.translatable("guidebook.role.title." + roleID)).append(" -").withColor(roleInfo.get(roleID).color()));
        roleCredits.text(Component.translatable("guidebook.role.credits").append(Component.translatable("guidebook.namespace." + roleInfo.get(roleID).namespace()).withStyle(Style.EMPTY.withItalic(true))).withColor(0xAAAAAA));
        if (roleCreators.containsKey(roleID)) {
            roleCredits.text(roleCredits.text().copy().append(Component.literal(" (")).withStyle(Style.EMPTY.withItalic(false)).append(Component.translatable("guidebook.role.creator")).append(roleCreators.get(roleID)).append(")"));
        }

        roleDescription.text(createRoleDescription(roleID));

        if (Objects.equals(roleID, "noellesroles:starstruck")) {
            if (StarstruckConstants.guidebookTaskReducesCooldown()) {
                roleDescription.text(roleDescription.text().copy().append(Component.translatable(
                        "guidebook.role.description.noellesroles:starstruck.cooldown_decreased",
                        StarstruckConstants.guidebookTaskCooldownReductionSeconds()
                )));
            }
        }

        this.displayedEntryButton = newButton;
    }

    private static Component createRoleDescription(String roleId) {
        String key = "guidebook.role.description." + roleId;
        // 侦探和先知的距离、金币与时间由 NoellesRoles 的玩法常量提供。
        if (roleId.equals("noellesroles:detective")) {
            return Component.translatable(key, DetectiveConstants.guidebookDescriptionArguments());
        }
        if (roleId.equals("noellesroles:prophet")) {
            return Component.translatable(key, ProphetConstants.guidebookDescriptionArguments());
        }
        // 教授时长、距离和冷却与 NoellesRoles 的实际玩法配置保持一致。
        if (roleId.equals("noellesroles:professor")) {
            return Component.translatable(key, ProfessorConstants.guidebookDescriptionArguments());
        }
        // 静语者文案和当前能力数值都由 NoellesRoles 提供，独立于旧指南书的共用占位表。
        if (roleId.equals("noellesroles:muzzler")) {
            return Component.translatable(key, MuzzlerConstants.guidebookDescriptionArguments());
        }
        // 皮卡丘按独立的索引读取 NoellesRoles 当前技能名称和数值。
        if (roleId.equals("noellesroles:pikachu")) {
            return Component.translatable(key, PikachuConstants.guidebookDescriptionArguments());
        }
        return Component.translatable(key,
                Component.translatable("guidebook.parameter.setting"),
                // 星界使者已搬到 NoellesRoles，这里通过 getter 运行时读取 NoellesRoles 当前常量，避免绿皮书继续依赖 Starry 旧配置。
                StarstruckConstants.guidebookAbilityCooldownSeconds(),
                StarstruckConstants.guidebookAbilityDurationSeconds(),
                // 过敏患者也已迁移到 NoellesRoles，概率与持续时间统一读取迁移后的词条常量。
                AllergicConstants.guidebookTotalChance(),
                AllergicConstants.guidebookNothingChance(),
                AllergicConstants.guidebookInstinctChance(),
                AllergicConstants.guidebookShieldChance(),
                AllergicConstants.guidebookPoisonChance(),
                // 保留旧静语者的占位位置，后续职业和词条的本地化索引仍从原位置读取。
                null,
                null,
                // 扒手和死灵法师已从 StupidExpress 搬到 NoellesRoles，绿皮书同步读取搬运后的职业常量。
                AvariciousConstants.guidebookMaxDistance(),
                AvariciousConstants.guidebookPayoutPerPlayer(),
                NecromancerConstants.guidebookReviveCooldownMinutes(),
                AllergicConstants.guidebookInstinctDurationSeconds(),
                // 保留旧 %13$s 的整数分钟和 %14$s 的过敏透视时长。新指南用 %15$s 读取完整冷却秒数，避免把 2 分 30 秒截成 2 分钟。
                NecromancerConstants.guidebookReviveCooldownSeconds()
        );
    }

    public void openToEntry(String roleID) {
        setDisplayedEntry(roleID);

        CollapsibleContainer roleContainer = this.currentRoleButtonList.childById(CollapsibleContainer.class, "category.roles");
        CollapsibleContainer goodRoleContainer = this.currentRoleButtonList.childById(CollapsibleContainer.class, "category.roles.good");
        CollapsibleContainer vigilanteRoleContainer = this.currentRoleButtonList.childById(CollapsibleContainer.class, "category.roles.vigilante");
        CollapsibleContainer neutralRoleContainer = this.currentRoleButtonList.childById(CollapsibleContainer.class, "category.roles.neutral");
        CollapsibleContainer evilRoleContainer = this.currentRoleButtonList.childById(CollapsibleContainer.class, "category.roles.evil");
        CollapsibleContainer modifierContainer = this.currentRoleButtonList.childById(CollapsibleContainer.class, "category.modifiers");

        if (roleInfo.get(roleID).guidebookEntry() == GuidebookEntry.GOOD) {
            if (!roleContainer.expanded()) roleContainer.toggleExpansion();
            if (!goodRoleContainer.expanded()) goodRoleContainer.toggleExpansion();
        }
        if (roleInfo.get(roleID).guidebookEntry() == GuidebookEntry.VIGILANTE) {
            // 快速跳转到原版或扩展义警时，同时展开职业总分类和义警子分类，确保目标按钮可见。
            if (!roleContainer.expanded()) roleContainer.toggleExpansion();
            if (!vigilanteRoleContainer.expanded()) vigilanteRoleContainer.toggleExpansion();
        }
        if (roleInfo.get(roleID).guidebookEntry() == GuidebookEntry.NEUTRAL) {
            if (!roleContainer.expanded()) roleContainer.toggleExpansion();
            if (!neutralRoleContainer.expanded()) neutralRoleContainer.toggleExpansion();
        }
        if (roleInfo.get(roleID).guidebookEntry() == GuidebookEntry.EVIL) {
            if (!roleContainer.expanded()) roleContainer.toggleExpansion();
            if (!evilRoleContainer.expanded()) evilRoleContainer.toggleExpansion();
        }
        if (roleInfo.get(roleID).type() == RoleType.MODIFIER) {
            if (!modifierContainer.expanded()) modifierContainer.toggleExpansion();
        }

        this.currentRoleButtonList.scrollTo(roleButtons.get(roleID));
    }

    @Override
    public void render(GuiGraphics context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);

        if (this.currentQuickTravelList == null) return;

        CollapsibleContainer quickTravelContainer = this.currentQuickTravelList.childById(CollapsibleContainer.class, "quick_travel_container");

        Player player = Minecraft.getInstance().player;
        GameWorldComponent game = GameWorldComponent.KEY.get(player.level());
        if (!game.isRunning()) return;
        if (!GameFunctions.isPlayerAliveAndSurvival(player)) return;

        if (quickTravelContainer.expanded()) {
            this.currentQuickTravelList.verticalSizing(Sizing.expand(30));
            this.currentRoleButtonList.verticalSizing(Sizing.expand(70));
        } else {
            this.currentQuickTravelList.verticalSizing(Sizing.expand(10));
            this.currentRoleButtonList.verticalSizing(Sizing.expand(90));
        }
    }


}
