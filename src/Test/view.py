# view2.py
import matplotlib.pyplot as plt
import pandas as pd
import matplotlib.patheffects as pe
from pathlib import Path
import re

HERE = Path(__file__).resolve().parent

def find_file(name: str):
    """현재 폴더, 상위 폴더 2단계, CWD에서 파일 탐색"""
    candidates = [
        HERE / name,
        HERE.parent / name,
        HERE.parent.parent / name,
        Path.cwd() / name,
    ]
    for p in candidates:
        if p.exists():
            return p
    return None

# ── 파일 찾기 (여러 이름도 지원) ──
CITIES_CSV  = find_file("cities.csv")
ROUTE_CSV   = find_file("optimal_route.csv") or find_file("best_route.csv")
FITNESS_CSV = find_file("fitness_by_generation.csv") or find_file("generation_data.csv")

# cities.csv 없으면 자동 생성(제공한 30개 고정 좌표)
if CITIES_CSV is None:
    CITIES_CSV = HERE / "cities.csv"
    data = [
        (0, 12.4, 45.7), (1, 34.8, 67.1), (2, 89.5, 12.6), (3, 54.2, 88.4),
        (4, 22.1, 19.5), (5, 73.3, 52.9), (6, 16.8, 80.0), (7, 62.5, 25.4),
        (8, 45.1, 39.0), (9, 90.3, 75.6), (10, 11.7, 61.2), (11, 78.2, 32.5),
        (12, 24.3, 12.7), (13, 31.6, 54.1), (14, 50.5, 16.9), (15, 69.0, 69.3),
        (16, 80.4, 45.2), (17, 60.8, 10.1), (18, 14.5, 33.3), (19, 47.9, 78.0),
        (20, 28.0, 64.8), (21, 83.7, 20.9), (22, 18.2, 49.6), (23, 77.5, 59.4),
        (24, 35.2, 27.7), (25, 67.1, 81.5), (26, 41.0, 73.8), (27, 58.6, 36.4),
        (28, 25.9, 88.8), (29, 92.0, 41.3),
    ]
    pd.DataFrame(data, columns=["id", "x", "y"]).to_csv(CITIES_CSV, index=False)

def parse_route_ids(path: Path):
    """
    optimal_route.csv / best_route.csv에서
    - order 컬럼으로 정렬
    - city_id(또는 City ID)에서 숫자만 추출
    """
    df = pd.read_csv(path)
    cols_norm = {c: c.strip().lower().replace(" ", "_") for c in df.columns}
    df = df.rename(columns=cols_norm)

    order_col = next((c for c in ("order", "idx", "sequence", "seq") if c in df.columns), None)
    city_col  = next((c for c in ("city_id", "city", "cityid") if c in df.columns), None)
    if city_col is None:
        city_col = next((c for c in df.columns if "city" in c and "id" in c), None)
    if city_col is None:
        city_col = df.columns[1] if len(df.columns) >= 2 else df.columns[0]

    if order_col is not None:
        df = df.sort_values(
            by=order_col,
            key=lambda s: s.astype(str).str.extract(r"(\d+)")[0].astype(int)
        )

    ids = (
        df[city_col].astype(str)
        .str.extract(r"(\d+)")[0]
        .dropna()
        .astype(int)
        .tolist()
    )
    return ids

def plot_cities(ax):
    cities = pd.read_csv(CITIES_CSV)  # id,x,y
    depot = cities[cities["id"] == 0].iloc[0]
    ax.scatter(depot["x"], depot["y"], s=600, c="red", marker="*", zorder=5, label="Start/End")
    ax.text(depot["x"], depot["y"], "0", ha="center", va="center", fontsize=12, color="yellow", zorder=6)

    rest = cities[cities["id"] != 0]
    ax.scatter(rest["x"], rest["y"], s=120, zorder=3, label="Cities")
    for _, r in rest.iterrows():
        ax.text(r["x"], r["y"], str(int(r["id"])), ha="center", va="center", fontsize=9, zorder=4)

    ax.set_title("City Layout")
    ax.set_xlabel("X")
    ax.set_ylabel("Y", rotation=0, labelpad=15)
    ax.set_xlim(0, 100); ax.set_ylim(0, 100)
    ax.set_aspect("equal", adjustable="box")
    ax.grid(True, alpha=0.35)
    ax.legend()

def plot_best_route(ax):
    if ROUTE_CSV is None:
        ax.set_title("optimal_route.csv not found")
        return

    cities = pd.read_csv(CITIES_CSV).set_index("id")
    route  = parse_route_ids(ROUTE_CSV)
    if not route:
        ax.set_title("No route data")
        return

    if route[0] != route[-1]:
        route.append(route[0])

    xs = [cities.loc[i, "x"] for i in route]
    ys = [cities.loc[i, "y"] for i in route]
    ax.plot(xs, ys, linewidth=2.0, c="green", zorder=1)

    home = cities.loc[0]
    ax.scatter(home["x"], home["y"], s=600, c="red", marker="*", zorder=5, label="Start/End")
    ax.text(home["x"], home["y"], "0", fontsize=12, color="yellow",
            ha="center", va="center", fontweight="bold", zorder=6)

    rest_ids = [i for i in route if i != 0]
    rest_xs  = [cities.loc[i, "x"] for i in rest_ids]
    rest_ys  = [cities.loc[i, "y"] for i in rest_ids]
    ax.scatter(rest_xs, rest_ys, s=120, zorder=2, label="Cities")
    for cid in rest_ids:
        cx, cy = cities.loc[cid, "x"], cities.loc[cid, "y"]
        ax.text(cx, cy, str(cid), fontsize=9, color="black",
                ha="center", va="center", zorder=3,
                path_effects=[pe.withStroke(linewidth=0.5)])

    for i in range(len(route) - 1):
        s = cities.loc[route[i]]; e = cities.loc[route[i + 1]]
        ax.annotate('', xy=(e["x"], e["y"]), xytext=(s["x"], s["y"]),
                    arrowprops=dict(facecolor='green', edgecolor='green', arrowstyle='->', lw=2))

    ax.set_title("Optimal Route")
    ax.set_xlabel("X")
    ax.set_ylabel("Y", rotation=0, labelpad=15)
    ax.set_xlim(0, 100); ax.set_ylim(0, 100)
    ax.set_aspect("equal", adjustable="box")
    ax.grid(True, alpha=0.35)
    ax.legend()

# ── 진화 대시보드 ─────────────────────────────────────────────────────────────
def _normalize_cols(df: pd.DataFrame):
    m = {c: c.strip().lower().replace(" ", "_") for c in df.columns}
    return df.rename(columns=m)

def plot_evolution_dashboard():
    if FITNESS_CSV is None or not Path(FITNESS_CSV).exists():
        return

    df = pd.read_csv(FITNESS_CSV)
    df = _normalize_cols(df)

    gen_col   = next((c for c in ("generation","gen","iter","epoch") if c in df.columns), None)
    best_col  = next((c for c in ("best_distance","best","min","bestdist") if c in df.columns), None)
    avg_col   = next((c for c in ("avg_distance","average_distance","avg","mean") if c in df.columns), None)
    worst_col = next((c for c in ("worst_distance","worst","max") if c in df.columns), None)

    if gen_col is None:
        num_cols = [c for c in df.columns if pd.api.types.is_numeric_dtype(df[c])]
        if num_cols: gen_col = num_cols[0]
    if best_col is None:
        num_cols = [c for c in df.columns if pd.api.types.is_numeric_dtype(df[c])]
        if len(num_cols) >= 2: best_col = num_cols[1]
        else: return

    g = df[gen_col].astype(int).reset_index(drop=True)
    b = df[best_col].astype(float).reset_index(drop=True)
    a = df[avg_col].astype(float).reset_index(drop=True) if avg_col else None
    w = df[worst_col].astype(float).reset_index(drop=True) if worst_col else None

    # 👉 worst 데이터 유무에 따라 레이아웃 자동 선택
    if w is None:
        fig, axes = plt.subplots(1, 2, figsize=(12, 5), dpi=110)
        ax1, ax2 = axes
        ax3 = None
    else:
        fig, axes = plt.subplots(1, 3, figsize=(16, 4.8), dpi=110)
        ax1, ax2, ax3 = axes

    # 1) Best Distance + 숫자 주석
    ax1.plot(g, b, lw=2, label="Best Distance")
    ax1.fill_between(g, b, alpha=0.15)
    ax1.set_title("Evolution of Best Route Distance")
    ax1.set_xlabel("Generation"); ax1.set_ylabel("Distance", rotation=0, labelpad=15)
    ax1.grid(True, alpha=0.3); ax1.legend()

    # 숫자 말풍선(첫/마지막)
    start_x, start_y = g.iloc[0], b.iloc[0]
    end_x,   end_y   = g.iloc[-1], b.iloc[-1]
    ax1.scatter([start_x, end_x], [start_y, end_y], c="red", zorder=5)
    ax1.annotate(f"{start_y:.1f}", xy=(start_x, start_y),
                xytext=(start_x + (g.max()*0.02), start_y + (b.max()*0.04)),
                bbox=dict(boxstyle="round,pad=0.3", fc="yellow", ec="black", alpha=0.9),
                arrowprops=dict(arrowstyle="->", lw=1.2))
    ax1.annotate(f"{end_y:.1f}", xy=(end_x, end_y),
                xytext=(end_x - (g.max()*0.12), end_y + (b.max()*0.04)),
                bbox=dict(boxstyle="round,pad=0.3", fc="yellow", ec="black", alpha=0.9),
                arrowprops=dict(arrowstyle="->", lw=1.2))

    # 2) Convergence (Average vs Best)
    ax2.plot(g, b, lw=2, label="Best Distance")
    if a is not None:
        ax2.plot(g, a, lw=2, label="Average Distance")
    ax2.set_title("Convergence Analysis")
    ax2.set_xlabel("Generation"); ax2.set_ylabel("Distance", rotation=0, labelpad=15)
    ax2.grid(True, alpha=0.3); ax2.legend()

    plt.tight_layout()
    plt.show()

# ── 메인 ─────────────────────────────────────────────────────────────────────
def main():
    print("읽는 경로:",
        f" - {CITIES_CSV}",
        f" - {ROUTE_CSV}",
        f" - {FITNESS_CSV}", sep="\n")

    # 1) 첫 번째 창: 레이아웃 + 경로
    fig, ax = plt.subplots(1, 2, figsize=(14, 7))
    plot_cities(ax[0])
    plot_best_route(ax[1])
    plt.tight_layout()
    plt.show(block=True)  # 창을 닫을 때까지 대기

    # 2) 두 번째 창: 진화 대시보드
    plot_evolution_dashboard()  # 첫 창을 닫으면 실행됨

if __name__ == "__main__":
    main()
