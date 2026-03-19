import { useState } from 'react';
import { DollarSign, Heart, CircleDollarSign, TrendingUp } from 'lucide-react';
import { AreaChart, Area, XAxis, YAxis, Tooltip, ResponsiveContainer } from 'recharts';
import Card from '@/components/card';
import Chip from '@/components/chip';

// ---------------------------------------------------------------------------
// Mock 데이터
// ---------------------------------------------------------------------------
const MONTHLY_KPI = {
  donationKRW: '4,821만원',
  donationCount: '4,821건',
  issuedRFL: '48,210',
  usedRFL: '21,400',
};

const REGION_CHART_DATA: Record<
  string,
  Record<string, { month: string; value: number }[]>
> = {
  '서울특별시 강남구': {
    amount: [
      { month: '2025-11', value: 1230 },
      { month: '2025-12', value: 1350 },
      { month: '2026-01', value: 1500 },
      { month: '2026-02', value: 1520 },
      { month: '2026-03', value: 1845 },
    ],
    count: [
      { month: '2025-11', value: 1220 },
      { month: '2025-12', value: 1300 },
      { month: '2026-01', value: 1500 },
      { month: '2026-02', value: 1550 },
      { month: '2026-03', value: 1842 },
    ],
    merchants: [
      { month: '2025-11', value: 290 },
      { month: '2025-12', value: 298 },
      { month: '2026-01', value: 305 },
      { month: '2026-02', value: 310 },
      { month: '2026-03', value: 312 },
    ],
  },
  '경기도 성남시 분당구': {
    amount: [
      { month: '2025-11', value: 820 },
      { month: '2025-12', value: 880 },
      { month: '2026-01', value: 910 },
      { month: '2026-02', value: 950 },
      { month: '2026-03', value: 926 },
    ],
    count: [
      { month: '2025-11', value: 380 },
      { month: '2025-12', value: 410 },
      { month: '2026-01', value: 430 },
      { month: '2026-02', value: 450 },
      { month: '2026-03', value: 1203 },
    ],
    merchants: [
      { month: '2025-11', value: 120 },
      { month: '2025-12', value: 125 },
      { month: '2026-01', value: 128 },
      { month: '2026-02', value: 130 },
      { month: '2026-03', value: 133 },
    ],
  },
  '부산광역시 해운대구': {
    amount: [
      { month: '2025-11', value: 610 },
      { month: '2025-12', value: 650 },
      { month: '2026-01', value: 690 },
      { month: '2026-02', value: 710 },
      { month: '2026-03', value: 732 },
    ],
    count: [
      { month: '2025-11', value: 260 },
      { month: '2025-12', value: 280 },
      { month: '2026-01', value: 290 },
      { month: '2026-02', value: 300 },
      { month: '2026-03', value: 984 },
    ],
    merchants: [
      { month: '2025-11', value: 88 },
      { month: '2025-12', value: 91 },
      { month: '2026-01', value: 94 },
      { month: '2026-02', value: 96 },
      { month: '2026-03', value: 98 },
    ],
  },
};

// ---------------------------------------------------------------------------
// 탭 정의
// ---------------------------------------------------------------------------
type TabType = 'amount' | 'count' | 'merchants';

const TABS: { label: string; value: TabType }[] = [
  { label: '누적 금액', value: 'amount' },
  { label: '기부 건수', value: 'count' },
  { label: '참여 가맹점', value: 'merchants' },
];

const CHART_TITLE: Record<TabType, string> = {
  amount: '누적 기부 금액 추이 (단위: 만원)',
  count: '기부 건수 추이',
  merchants: '참여 가맹점 추이',
};

const CHART_COLORS: Record<TabType, { stroke: string; fill: string }> = {
  amount: { stroke: 'var(--primary)', fill: 'rgba(37, 99, 235, 0.2)' },
  count: { stroke: 'var(--success)', fill: 'rgba(34, 197, 94, 0.2)' },
  merchants: { stroke: 'var(--warning)', fill: 'rgba(249, 115, 22, 0.2)' },
};

// ---------------------------------------------------------------------------
// OnboardingContent
// ---------------------------------------------------------------------------
export default function OnboardingContent() {
  const [selectedRegion, setSelectedRegion] = useState('서울특별시 강남구');
  const [activeTab, setActiveTab] = useState<TabType>('amount');

  const chartData = REGION_CHART_DATA[selectedRegion][activeTab];
  const { stroke: strokeColor, fill: fillColor } = CHART_COLORS[activeTab];
  const chartTitle = CHART_TITLE[activeTab];

  return (
    <div className="flex flex-col gap-6">
      {/* ------------------------------------------------------------------ */}
      {/* 월별 기부 현황 카드                                                 */}
      {/* ------------------------------------------------------------------ */}
      <Card>
        <p
          style={{
            fontSize: 'var(--font-h2)',
            fontWeight: 'var(--weight-bold)',
            color: 'var(--foreground)',
            paddingBottom: 12,
            marginBottom: 16,
            borderBottom: '1px solid var(--border)',
          }}
        >
          월별 기부 현황
        </p>

        <div className="grid grid-cols-2 gap-4">
          {[
            {
              icon: <DollarSign size={24} style={{ color: 'var(--primary)' }} />,
              label: '기부 금액',
              value: MONTHLY_KPI.donationKRW,
            },
            {
              icon: <Heart size={24} style={{ color: 'var(--success)' }} />,
              label: '기부 횟수',
              value: MONTHLY_KPI.donationCount,
            },
            {
              icon: <CircleDollarSign size={24} style={{ color: 'var(--warning)' }} />,
              label: '발행 RFL',
              value: MONTHLY_KPI.issuedRFL,
            },
            {
              icon: <TrendingUp size={24} style={{ color: 'var(--primary-strong)' }} />,
              label: '사용 RFL',
              value: MONTHLY_KPI.usedRFL,
            },
          ].map((item) => (
            <div key={item.label} className="flex flex-col items-center gap-2 py-3">
              {item.icon}
              <p style={{ fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)' }}>
                {item.label}
              </p>
              <p
                style={{
                  fontSize: 'var(--font-h2)',
                  fontWeight: 'var(--weight-bold)',
                  color: 'var(--foreground)',
                }}
              >
                {item.value}
              </p>
            </div>
          ))}
        </div>
      </Card>

      {/* ------------------------------------------------------------------ */}
      {/* 지역별 누적 통계 카드                                               */}
      {/* ------------------------------------------------------------------ */}
      <Card>
        <p
          style={{
            fontSize: 'var(--font-h2)',
            fontWeight: 'var(--weight-bold)',
            color: 'var(--foreground)',
            marginBottom: 12,
          }}
        >
          지역별 누적 통계
        </p>

        {/* 지역 선택 드롭다운 */}
        <select
          className="input-base"
          value={selectedRegion}
          onChange={(e) => setSelectedRegion(e.target.value)}
          style={{ color: 'var(--foreground)' }}
        >
          {Object.keys(REGION_CHART_DATA).map((region) => (
            <option key={region} value={region}>
              {region}
            </option>
          ))}
        </select>

        {/* 탭 */}
        <div className="flex gap-2 my-4">
          {TABS.map((tab) => (
            <Chip
              key={tab.value}
              label={tab.label}
              active={activeTab === tab.value}
              onClick={() => setActiveTab(tab.value)}
            />
          ))}
        </div>

        {/* 차트 제목 */}
        <p
          style={{
            fontSize: 'var(--font-body)',
            fontWeight: 'var(--weight-semibold)',
            color: 'var(--foreground)',
            marginBottom: 12,
          }}
        >
          {chartTitle}
        </p>

        {/* 영역 차트 */}
        <ResponsiveContainer width="100%" height={200}>
          <AreaChart data={chartData}>
            <XAxis dataKey="month" tick={{ fontSize: 11, fill: 'var(--muted-foreground)' }} />
            <YAxis tick={{ fontSize: 11, fill: 'var(--muted-foreground)' }} />
            <Tooltip
              contentStyle={{
                background: 'var(--card)',
                border: '1px solid var(--border)',
                borderRadius: 8,
              }}
              labelStyle={{ color: 'var(--foreground)' }}
              itemStyle={{ color: 'var(--muted-foreground)' }}
            />
            <Area
              type="monotone"
              dataKey="value"
              stroke={strokeColor}
              fill={fillColor}
              strokeWidth={2}
            />
          </AreaChart>
        </ResponsiveContainer>
      </Card>

    </div>
  );
}
