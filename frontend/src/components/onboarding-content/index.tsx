import { useMemo, useState, useEffect } from "react";
import { DollarSign, Heart, CircleDollarSign, TrendingUp } from "lucide-react";
import {
  AreaChart,
  Area,
  XAxis,
  YAxis,
  Tooltip,
  ResponsiveContainer,
} from "recharts";
import Card from "@/components/card";
import Chip from "@/components/chip";

const MONTHLY_KPI = [
  {
    icon: (
      <DollarSign
        size={34}
        strokeWidth={1.8}
        style={{ color: "var(--primary)" }}
      />
    ),
    label: "기부 금액",
    value: "4,821만원",
    tone: "pink",
  },
  {
    icon: (
      <Heart size={34} strokeWidth={1.8} style={{ color: "var(--success)" }} />
    ),
    label: "기부 횟수",
    value: "4,821건",
    tone: "green",
  },
  {
    icon: (
      <CircleDollarSign
        size={34}
        strokeWidth={1.8}
        style={{ color: "var(--warning)" }}
      />
    ),
    label: "발행 RFL",
    value: "48,210",
    tone: "peach",
  },
  {
    icon: (
      <TrendingUp
        size={34}
        strokeWidth={1.8}
        style={{ color: "var(--primary-strong)" }}
      />
    ),
    label: "사용 RFL",
    value: "21,400",
    tone: "violet",
  },
];

interface ChartPoint {
  month: string;
  value: number;
}

type DistrictStatGroup = {
  amount: ChartPoint[];
  count: ChartPoint[];
  merchants: ChartPoint[];
};

type RegionStatGroup = {
  districts: Record<string, DistrictStatGroup>;
};

const REGION_DATA: Record<string, RegionStatGroup> = {
  서울특별시: {
    districts: {
      강남구: {
        amount: [
          { month: "11월", value: 620 },
          { month: "12월", value: 980 },
          { month: "1월", value: 1200 },
          { month: "2월", value: 1180 },
          { month: "3월", value: 1845 },
        ],
        count: [
          { month: "11월", value: 540 },
          { month: "12월", value: 810 },
          { month: "1월", value: 950 },
          { month: "2월", value: 920 },
          { month: "3월", value: 1400 },
        ],
        merchants: [
          { month: "11월", value: 80 },
          { month: "12월", value: 95 },
          { month: "1월", value: 112 },
          { month: "2월", value: 118 },
          { month: "3월", value: 145 },
        ],
      },
      마포구: {
        // 완만한 꾸준 상승형
        amount: [
          { month: "11월", value: 310 },
          { month: "12월", value: 340 },
          { month: "1월", value: 375 },
          { month: "2월", value: 410 },
          { month: "3월", value: 450 },
        ],
        count: [
          { month: "11월", value: 280 },
          { month: "12월", value: 305 },
          { month: "1월", value: 330 },
          { month: "2월", value: 360 },
          { month: "3월", value: 395 },
        ],
        merchants: [
          { month: "11월", value: 52 },
          { month: "12월", value: 57 },
          { month: "1월", value: 62 },
          { month: "2월", value: 66 },
          { month: "3월", value: 71 },
        ],
      },
      송파구: {
        // 일시 하락 후 급반등형
        amount: [
          { month: "11월", value: 480 },
          { month: "12월", value: 430 },
          { month: "1월", value: 390 },
          { month: "2월", value: 620 },
          { month: "3월", value: 950 },
        ],
        count: [
          { month: "11월", value: 390 },
          { month: "12월", value: 350 },
          { month: "1월", value: 320 },
          { month: "2월", value: 510 },
          { month: "3월", value: 780 },
        ],
        merchants: [
          { month: "11월", value: 65 },
          { month: "12월", value: 62 },
          { month: "1월", value: 60 },
          { month: "2월", value: 74 },
          { month: "3월", value: 98 },
        ],
      },
    },
  },
  부산광역시: {
    districts: {
      해운대구: {
        // 계단형 (구간마다 점프)
        amount: [
          { month: "11월", value: 290 },
          { month: "12월", value: 295 },
          { month: "1월", value: 530 },
          { month: "2월", value: 540 },
          { month: "3월", value: 820 },
        ],
        count: [
          { month: "11월", value: 180 },
          { month: "12월", value: 185 },
          { month: "1월", value: 340 },
          { month: "2월", value: 350 },
          { month: "3월", value: 560 },
        ],
        merchants: [
          { month: "11월", value: 38 },
          { month: "12월", value: 39 },
          { month: "1월", value: 62 },
          { month: "2월", value: 64 },
          { month: "3월", value: 95 },
        ],
      },
      수영구: {
        // 완만 상승 후 급등형
        amount: [
          { month: "11월", value: 210 },
          { month: "12월", value: 230 },
          { month: "1월", value: 250 },
          { month: "2월", value: 270 },
          { month: "3월", value: 610 },
        ],
        count: [
          { month: "11월", value: 140 },
          { month: "12월", value: 155 },
          { month: "1월", value: 168 },
          { month: "2월", value: 180 },
          { month: "3월", value: 430 },
        ],
        merchants: [
          { month: "11월", value: 28 },
          { month: "12월", value: 31 },
          { month: "1월", value: 33 },
          { month: "2월", value: 36 },
          { month: "3월", value: 72 },
        ],
      },
      부산진구: {
        // 고점 후 조정, 재상승형
        amount: [
          { month: "11월", value: 380 },
          { month: "12월", value: 620 },
          { month: "1월", value: 490 },
          { month: "2월", value: 510 },
          { month: "3월", value: 730 },
        ],
        count: [
          { month: "11월", value: 240 },
          { month: "12월", value: 420 },
          { month: "1월", value: 310 },
          { month: "2월", value: 330 },
          { month: "3월", value: 490 },
        ],
        merchants: [
          { month: "11월", value: 44 },
          { month: "12월", value: 58 },
          { month: "1월", value: 51 },
          { month: "2월", value: 53 },
          { month: "3월", value: 68 },
        ],
      },
    },
  },
  대전광역시: {
    districts: {
      유성구: {
        // 초반 저조 후 후반 집중 성장형
        amount: [
          { month: "11월", value: 120 },
          { month: "12월", value: 130 },
          { month: "1월", value: 145 },
          { month: "2월", value: 340 },
          { month: "3월", value: 680 },
        ],
        count: [
          { month: "11월", value: 80 },
          { month: "12월", value: 88 },
          { month: "1월", value: 95 },
          { month: "2월", value: 230 },
          { month: "3월", value: 470 },
        ],
        merchants: [
          { month: "11월", value: 18 },
          { month: "12월", value: 20 },
          { month: "1월", value: 22 },
          { month: "2월", value: 44 },
          { month: "3월", value: 78 },
        ],
      },
      서구: {
        // 꾸준한 완만 성장형
        amount: [
          { month: "11월", value: 240 },
          { month: "12월", value: 265 },
          { month: "1월", value: 290 },
          { month: "2월", value: 318 },
          { month: "3월", value: 350 },
        ],
        count: [
          { month: "11월", value: 160 },
          { month: "12월", value: 175 },
          { month: "1월", value: 192 },
          { month: "2월", value: 210 },
          { month: "3월", value: 232 },
        ],
        merchants: [
          { month: "11월", value: 33 },
          { month: "12월", value: 36 },
          { month: "1월", value: 40 },
          { month: "2월", value: 44 },
          { month: "3월", value: 48 },
        ],
      },
      중구: {
        // 등락 반복 후 최고점형
        amount: [
          { month: "11월", value: 310 },
          { month: "12월", value: 260 },
          { month: "1월", value: 380 },
          { month: "2월", value: 330 },
          { month: "3월", value: 590 },
        ],
        count: [
          { month: "11월", value: 200 },
          { month: "12월", value: 165 },
          { month: "1월", value: 250 },
          { month: "2월", value: 215 },
          { month: "3월", value: 410 },
        ],
        merchants: [
          { month: "11월", value: 40 },
          { month: "12월", value: 35 },
          { month: "1월", value: 48 },
          { month: "2월", value: 43 },
          { month: "3월", value: 72 },
        ],
      },
    },
  },
};

type RegionKey = keyof typeof REGION_DATA;
type TabType = "amount" | "count" | "merchants";

const TABS: { label: string; value: TabType }[] = [
  { label: "누적 금액", value: "amount" },
  { label: "기부 건수", value: "count" },
  { label: "참여 가맹점", value: "merchants" },
];

const CHART_TITLE: Record<TabType, string> = {
  amount: "누적 기부 금액 추이 (단위: 만원)",
  count: "누적 기부 건수 추이",
  merchants: "참여 가맹점 추이",
};

const CHART_COLORS: Record<TabType, { stroke: string; fill: string }> = {
  amount: { stroke: "#5f7ef4", fill: "rgba(95, 126, 244, 0.28)" },
  count: { stroke: "#69bf8c", fill: "rgba(105, 191, 140, 0.22)" },
  merchants: { stroke: "#e4a35f", fill: "rgba(228, 163, 95, 0.22)" },
};

const CustomTooltip = ({ active, payload, label, activeTab }: any) => {
  if (active && payload && payload.length) {
    const unit =
      activeTab === "amount" ? "만원" : activeTab === "count" ? "건" : "곳";

    return (
      <div
        className="rounded-2xl border-none bg-white p-4 shadow-[0_8px_30px_rgb(0,0,0,0.12)]"
        style={{ minWidth: "120px" }}
      >
        <p className="mb-1 text-[12px] font-bold text-[var(--muted-foreground)]">
          {label} 기준
        </p>
        <p className="text-[18px] font-black text-[var(--foreground)]">
          {payload[0].value.toLocaleString()}
          <span className="ml-1 text-[14px] font-medium text-[var(--muted-foreground)]">
            {unit}
          </span>
        </p>
      </div>
    );
  }
  return null;
};

export default function OnboardingContent() {
  const [selectedRegion, setSelectedRegion] = useState<RegionKey>("서울특별시");
  const [selectedDistrict, setSelectedDistrict] = useState("강남구");
  const [activeTab, setActiveTab] = useState<TabType>("amount");

  const chartData = useMemo(
    () => REGION_DATA[selectedRegion].districts[selectedDistrict][activeTab],
    [selectedRegion, selectedDistrict, activeTab],
  );
  const districts = Object.keys(REGION_DATA[selectedRegion].districts);
  const { stroke } = CHART_COLORS[activeTab];

  const handleRegionChange = (value: RegionKey) => {
    setSelectedRegion(value);
    setSelectedDistrict(Object.keys(REGION_DATA[value].districts)[0]);
  };

  useEffect(() => {
    const timer = setTimeout(() => {
      document.querySelectorAll('.recharts-wrapper, .recharts-wrapper svg, .recharts-surface').forEach((el) => {
        (el as HTMLElement).setAttribute('tabindex', '-1');
        (el as HTMLElement).style.outline = 'none';
      });
    }, 100);
    return () => clearTimeout(timer);
  }, [chartData, activeTab]);

  return (
    <div className="flex flex-col gap-7">
      <Card className="rounded-[30px] px-5 py-6 sm:px-8 sm:py-8">
        <div className="text-center">
          <h2
            style={{
              margin: 0,
              fontSize: "26px",
              fontWeight: "var(--weight-bold)",
              letterSpacing: "-0.03em",
              color: "var(--foreground)",
            }}
          >
            월별 기부 현황
          </h2>
          <p
            style={{
              margin: "18px 0 0",
              color: "var(--muted-foreground)",
              fontSize: "15px",
              lineHeight: 1.7,
            }}
          >
            기부자 여러분 덕분에 세상은 조금씩 달콤해지고 있습니다.
          </p>
        </div>

        <div className="mt-8 grid grid-cols-2 gap-4">
          {MONTHLY_KPI.map((item) => (
            <div
              key={item.label}
              className="flex min-h-[190px] flex-col items-center justify-center rounded-[28px] px-4 py-6 text-center"
              style={{
                background:
                  item.tone === "green"
                    ? "linear-gradient(180deg, rgba(239, 248, 242, 0.92) 0%, rgba(243, 249, 246, 0.98) 100%)"
                    : item.tone === "peach"
                      ? "linear-gradient(180deg, rgba(251, 243, 234, 0.98) 0%, rgba(252, 247, 240, 0.95) 100%)"
                      : item.tone === "violet"
                        ? "linear-gradient(180deg, rgba(244, 241, 252, 0.98) 0%, rgba(247, 245, 251, 0.95) 100%)"
                        : "linear-gradient(180deg, rgba(252, 244, 248, 0.95) 0%, rgba(251, 248, 246, 0.95) 100%)",
              }}
            >
              <div className="mb-5">{item.icon}</div>
              <p
                style={{
                  margin: 0,
                  color: "var(--muted-foreground)",
                  fontSize: "15px",
                }}
              >
                {item.label}
              </p>
              <p
                style={{
                  margin: "12px 0 0",
                  color: "var(--foreground)",
                  fontSize: "25px",
                  fontWeight: "var(--weight-bold)",
                  letterSpacing: "-0.03em",
                }}
              >
                {item.value}
              </p>
            </div>
          ))}
        </div>
      </Card>

      <Card className="rounded-[30px] px-5 py-6 sm:px-8 sm:py-8">
        <h2
          style={{
            margin: 0,
            fontSize: "26px",
            fontWeight: "var(--weight-bold)",
            letterSpacing: "-0.03em",
            color: "var(--foreground)",
          }}
        >
          지역별 누적 통계
        </h2>

        <div className="mt-8 space-y-7">
          <div>
            <label
              htmlFor="region-select"
              style={{
                display: "block",
                marginBottom: 14,
                fontSize: "15px",
                color: "var(--muted-foreground)",
              }}
            >
              시/도 선택
            </label>
            <select
              id="region-select"
              className="input-base"
              value={selectedRegion}
              onChange={(event) =>
                handleRegionChange(event.target.value as RegionKey)
              }
              style={{ color: "var(--foreground)" }}
            >
              {Object.keys(REGION_DATA).map((region) => (
                <option key={region} value={region}>
                  {region}
                </option>
              ))}
            </select>
          </div>

          <div>
            <label
              htmlFor="district-select"
              style={{
                display: "block",
                marginBottom: 14,
                fontSize: "15px",
                color: "var(--muted-foreground)",
              }}
            >
              시/군/구 선택
            </label>
            <select
              id="district-select"
              className="input-base"
              value={selectedDistrict}
              onChange={(event) => setSelectedDistrict(event.target.value)}
              style={{ color: "var(--foreground)" }}
            >
              {districts.map((district) => (
                <option key={district} value={district}>
                  {district}
                </option>
              ))}
            </select>
          </div>
        </div>

        <div
          className="mt-8 flex gap-2 rounded-full p-1"
          style={{ background: "var(--input)" }}
        >
          {TABS.map((tab) => (
            <Chip
              key={tab.value}
              label={tab.label}
              active={activeTab === tab.value}
              onClick={() => setActiveTab(tab.value)}
              className="h-14 flex-1 rounded-full text-[15px] font-semibold"
            />
          ))}
        </div>

        <p
          style={{
            margin: "28px 0 16px",
            fontSize: "16px",
            fontWeight: "var(--weight-bold)",
            color: "var(--foreground)",
          }}
        >
          {CHART_TITLE[activeTab]}
        </p>

        <div style={{ height: 300 }}>
          <ResponsiveContainer width="100%" height={250}>
            <AreaChart
              data={chartData}
              margin={{ top: 10, right: 10, left: 0, bottom: 0 }}
              style={{ outline: 'none', WebkitTapHighlightColor: 'transparent' }}
              tabIndex={-1}
            >
              <defs>
                <linearGradient id="colorValue" x1="0" y1="0" x2="0" y2="1">
                  <stop offset="5%" stopColor={stroke} stopOpacity={0.3} />
                  <stop offset="95%" stopColor={stroke} stopOpacity={0} />
                </linearGradient>
              </defs>
              <XAxis
                dataKey="month"
                axisLine={false}
                tickLine={false}
                tick={{ fontSize: 12, fill: "var(--muted-foreground)" }}
              />
              <YAxis
                width={40}
                tickLine={false}
                axisLine={false}
                tick={{ fontSize: 11, fill: 'var(--muted-foreground)' }}
                tickFormatter={(v) => v === 0 ? '' : String(v)}
              />

              <Tooltip
                content={<CustomTooltip activeTab={activeTab} />}
                cursor={{
                  stroke: "var(--border)",
                  strokeWidth: 1,
                  strokeDasharray: "4 4",
                }}
              />

              <Area
                type="monotone"
                dataKey="value"
                stroke={stroke}
                strokeWidth={3}
                fillOpacity={1}
                fill="url(#colorValue)"
              />
            </AreaChart>
          </ResponsiveContainer>
        </div>
      </Card>
    </div>
  );
}
