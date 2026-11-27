# Immersion in Traffic Context

一个基于 **MCreator** 开发的 Minecraft **NeoForge 1.21.1** 模组，专注交通场景：可定制的沥青道路、交通信号灯、收费站升降杆与 ETC 收费系统，以及配套的工业与生存流程内容。

- **Mod ID**：`immersion_in_traffic_context`
- **版本**：1.21.1.4.1.1
- **许可**：GPLv3（见 `LICENSE`）
- **依赖**：NeoForge ≥ 21.1.232、Minecraft 1.21.1，JEI 为可选（用于配方展示）
- **语言**：简体中文 / English

---

## 主要功能

### 道路与交通设施
- 沥青路面、人行道、双黄线、各方向斑马线、路口与转向标线，铺在道路上可提升移动速度约 30%。
- 交通信号灯及信号灯杆，支持自定义红绿灯时序。
- 沥青搅拌站、石油矿石、液体石油等道路施工与工业流程内容。

### 收费站升降杆（Toll Barrier）
- 手写 OBJ 模型的 3.5 格升降杆，开杆时绕铰链做 0–90° 平滑旋转动画。
- 升降杆关闭时，整条杆臂具备真实物理碰撞，可挡住玩家与车辆；开启时放行。
- 可用**扳手**右键升降杆打开配置界面，自定义开杆时长、距离单价与杆长（1.0–7.0 格）。
- 多个升降杆之间动画与状态相互独立。

### ETC 收费系统
- 新增物品 **ETC**：对空气右键打开兑换界面，界面常显余额￥；支持绿宝石、钻石、下界合金锭、煤炭、铁锭、金锭、铜锭、原木兑换余额。
- 手持 ETC 右键升降杆触发通行：
  - **入口（x=0）**：记录当前杆位置与时间，免费开杆；
  - **出口（x=1）**：按距离费（默认 0.02￥/格，可自定义）加时间费（1 秒 = 0.001￥，不足 1￥免收）结算后开杆。
- 距离按两杆之间的实际坐标计算，价格以入口记录为准，避免中途改价影响行程。

### 其他内容
- 工业熔炉、抽屉柜、信号灯、罐头食品、电极、塑料锭、简易电路元件等生存与工业内容。
- 成就、JEI 配方、战利品表等配套内容。

项目共 306 个元素：38 个方块、22 个物品、12 个 GUI、158 个流程、47 个配方，以及流体、成就、命令等。

---

## 构建与运行

使用 **MCreator 2026.2**（项目记录版本 202600229418）打开本项目即可编辑与构建：

- 打开 `immersion_in_traffic_context.mcreator`
- 在 MCreator 中运行 `runClient` 启动开发环境客户端
- 使用 `gradlew build` 可生成模组 jar（产物在 `build/libs/`）

纯命令行构建（需 JDK 25 与 Gradle 环境）：

```bash
./gradlew build
```

---

## 项目结构

```
immersion_in_traffic_context/
├── immersion_in_traffic_context.mcreator   # MCreator 项目主文件（元素索引与语言映射）
├── elements/                                # 各元素的 .mod.json 定义
├── src/main/java/                           # 生成的 Java 源码（含自定义逻辑）
├── src/main/resources/
│   ├── assets/immersion_in_traffic_context/ # 模型、纹理、blockstate、语言文件
│   └── data/immersion_in_traffic_context/   # 配方、战利品表、标签等数据
├── models/                                  # 手工建模资源
├── build.gradle / gradle.properties          # Gradle 构建配置
├── CHANGELOG.zh-CN.md                       # 中文变更说明
└── CHANGELOG.md                             # English changelog
```

---

## 升降杆实现要点

- **立柱**（`TollBarrierBlock`）：`getShape()` 返回覆盖整条臂的超长形状，保证远端可点击；`getCollisionShape()` 只返回立柱本体。
- **臂段**（`TollBarrierArmBlock`）：隐藏方块，沿臂方向逐格生成；`getShape()` 为空不拦截射线，`getCollisionShape()` 提供细长碰撞体。臂段会校验锚点立柱存在且关闭，落单的臂段不会挡路。
- **渲染**（`TollBarrierRenderer`）：OBJ 臂模型以 standalone 方式注册，绕铰链旋转；动画进度存放于每个方块实体中，保证多杆独立动画。
- **配置**（`TollBarrierBlockEntity`）：开杆时长、距离单价、杆长存入 NBT；杆长变化时重建臂段并按比例缩放模型。

---

## 已知问题

- 若杆臂经过的格子已有实心方块，该格不会生成碰撞臂段，也不会破坏原有方块；正常在道路上方放置不受影响。
- 项目日志中部分旧 custom model 存在旋转角度/贴图告警，属于历史遗留资源问题，与本模块功能无关。

---

## 变更记录

参见 [CHANGELOG.zh-CN.md](CHANGELOG.zh-CN.md) 与 [CHANGELOG.md](CHANGELOG.md)。
