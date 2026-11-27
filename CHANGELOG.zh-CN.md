# 变更说明

**项目**：Immersion in Traffic Context
**日期**：2026-11-27
**范围**：收费站升降杆（Toll Barrier）物理碰撞、杆长配置与多杆动画修复

---

## 修复

### 多升降杆动画联动
- **问题**：存在多个升降杆时，通过 ETC 触发任意一个，所有升降杆都会同时播放抬杆动画。
- **根因**：动画进度 `animationProgress` 原本是 `TollBarrierRenderer`（`BlockEntityRenderer`）的实例字段。NeoForge 对同一种方块实体类型只创建**一个**渲染器实例，由所有同类方块实体共享，因此任一杆的开关状态都会驱动同一个进度值。
- **处理**：将动画进度改为每个 `TollBarrierBlockEntity` 的独立实例字段（新增 `getAnimationProgress()` / `setAnimationProgress(float)`），渲染器改为读写当前正在渲染的实体。该字段不写入 NBT、不参与同步，纯客户端视觉状态。
- **附带修正**：新加载的升降杆不再直接跳到目标角度，而是从降下位置（0）开始平滑过渡。

### MCreator 项目索引被覆盖
- **问题**：直接写入 `.mcreator` 的元素记录在 MCreator 打开项目时被其内存状态覆盖，导致新元素在界面中不可见；同时 `runClient` 报 `cannot find symbol TOLL_BARRIER_ARM`。
- **处理**：将方块注册移入 `ImmersionInTrafficContextModBlocks.java` 的用户代码保护区（`// Start of user code block custom blocks`），该区域不会被 MCreator 重新生成覆盖；`.mcreator` 中的元素记录保留供界面显示。

---

## 新增

### 整条杆的实体碰撞（多方块方案）
- 新增隐藏方块 `TollBarrierArm`（注册名 `toll_barrier_arm`），在杆臂经过的每个格子生成一个碰撞单元。
- 该方块的 `getShape()` 返回空，不拦截玩家右键射线；`getCollisionShape()` 在约 1.58–1.67 格高度提供细长碰撞体，使整条杆能真正阻挡玩家与车辆。
- 碰撞单元会校验锚点立柱存在且处于关闭状态，落单的单元不会挡路。
- 立柱的 `getShape()` 仍返回覆盖整条臂的超长形状以保证远端可点击；`getCollisionShape()` 则只保留立柱本体，职责分离。
- 放置立柱时自动生成碰撞单元，破坏立柱时清理；开杆/关杆时同步切换所有单元的碰撞状态。
- 碰撞单元只填入可被替换的格子，不会破坏已有的实心方块。

### 扳手调节杆长
- 配置界面新增"杆长（格）"输入框，范围 1.0–7.0，默认 3.5 格。
- 杆长存入方块实体的 NBT（`ArmLength`），保存时重建碰撞单元。
- OBJ 臂模型按 `长度 / 3.5` 比例缩放，点击判定形状同步按新长度重算。
- 配置界面的保存提示同步显示杆长。

---

## 验证

- `gradlew build` 与 `compileJava` 均通过。
- 使用真实 `VoxelShape.clip` 验证：点击射线命中远端杆身，碰撞单元在正确高度生效。
- 通过独立逻辑测试确认两个方块实体的动画进度互不干扰。
- `runClient` 冒烟测试中无本项目资源加载报错（日志中其他 custom model 的报错为项目原有问题）。

---

## 已知限制

- 若杆臂经过的格子已有实心方块，该格不会生成碰撞单元，也不会破坏原有方块。正常在道路上方放置升降杆不受影响。
- `BlockEntityRenderer` 渲染器实例被同类方块实体共享，任何逐实体的可变状态都必须放在方块实体中，不可放在渲染器实例字段。

---

## 涉及文件

- `src/main/java/net/mcreator/immersionintrafficcontext/block/TollBarrierBlock.java`
- `src/main/java/net/mcreator/immersionintrafficcontext/block/TollBarrierArmBlock.java`
- `src/main/java/net/mcreator/immersionintrafficcontext/block/entity/TollBarrierBlockEntity.java`
- `src/main/java/net/mcreator/immersionintrafficcontext/client/renderer/TollBarrierRenderer.java`
- `src/main/java/net/mcreator/immersionintrafficcontext/client/gui/TollBarrierConfigGUIScreen.java`
- `src/main/java/net/mcreator/immersionintrafficcontext/world/inventory/TollBarrierConfigGUIMenu.java`
- `src/main/java/net/mcreator/immersionintrafficcontext/procedures/TollBarrierConfigSaveProcedure.java`
- `src/main/java/net/mcreator/immersionintrafficcontext/init/ImmersionInTrafficContextModBlocks.java`
- `src/main/resources/assets/immersion_in_traffic_context/`（blockstates、models、textures、lang）
- `elements/` 与 `immersion_in_traffic_context.mcreator`
