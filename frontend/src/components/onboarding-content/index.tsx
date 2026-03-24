import { useMemo, useState } from 'react';
import { DollarSign, Heart, CircleDollarSign, TrendingUp } from 'lucide-react';
import { AreaChart, Area, XAxis, YAxis, Tooltip, ResponsiveContainer } from 'recharts';
import Card from '@/components/card';
import Chip from '@/components/chip';

const SUMMARY_STATS = [
  { label: '누적 기부금', value: '23.8억원', change: '12%' },
  { label: '기부 횟수', value: '12.8만회', change: '8%' },
  { label: '참여 가맹점', value: '3,217곳', change: '15%' },
];

const MONTHLY_KPI = [
  {
    icon: <DollarSign size={34} strokeWidth={1.8} style={{ color: 'var(--primary)' }} />,
    label: '기부 금액',
    value: '4,821만원',
    tone: 'pink',
  },
  {
    icon: <Heart size={34} strokeWidth={1.8} style={{ color: 'var(--success)' }} />,
    label: '기부 횟수',
    value: '4,821건',
    tone: 'green',
  },
  {
    icon: <CircleDollarSign size={34} strokeWidth={1.8} style={{ color: 'var(--warning)' }} />,
    label: '발행 RFL',
    value: '48,210',
    tone: 'peach',
  },
  {
    icon: <TrendingUp size={34} strokeWidth={1.8} style={{ color: 'var(--primary-strong)' }} />,
    label: '사용 RFL',
    value: '21,400',
    tone: 'violet',
  },
];

interface ChartPoint {
  month: string;
  value: number;
}

type RegionStatGroup = {
  districts: string[];
  amount: ChartPoint[];
  count: ChartPoint[];
  merchants: ChartPoint[];
};

const REGION_DATA: Record<string, RegionStatGroup> = {
  서울특별시: {
    districts: ['강남구', '마포구', '송파구'],
    amount: [
      { month: '11월', value: 1230 },
      { month: '12월', value: 1350 },
      { month: '1월', value: 1500 },
      { month: '2월', value: 1520 },
      { month: '3월', value: 1845 },
    ],
    count: [
      { month: '11월', value: 1120 },
      { month: '12월', value: 1260 },
      { month: '1월', value: 1390 },
      { month: '2월', value: 1480 },
      { month: '3월', value: 1710 },
    ],
    merchants: [
      { month: '11월', value: 250 },
      { month: '12월', value: 270 },
      { month: '1월', value: 292 },
      { month: '2월', value: 305 },
      { month: '3월', value: 317 },
    ],
  },
  부산광역시: {
    districts: ['해운대구', '수영구', '부산진구'],
    amount: [
      { month: '11월', value: 780 },
      { month: '12월', value: 850 },
      { month: '1월', value: 910 },
      { month: '2월', value: 980 },
      { month: '3월', value: 1105 },
    ],
    count: [
      { month: '11월', value: 420 },
      { month: '12월', value: 470 },
      { month: '1월', value: 520 },
      { month: '2월', value: 560 },
      { month: '3월', value: 680 },
    ],
    merchants: [
      { month: '11월', value: 118 },
      { month: '12월', value: 121 },
      { month: '1월', value: 126 },
      { month: '2월', value: 130 },
      { month: '3월', value: 133 },
    ],
  },
  대전광역시: {
    districts: ['유성구', '서구', '중구'],
    amount: [
      { month: '11월', value: 530 },
      { month: '12월', value: 590 },
      { month: '1월', value: 640 },
      { month: '2월', value: 690 },
      { month: '3월', value: 760 },
    ],
    count: [
      { month: '11월', value: 220 },
      { month: '12월', value: 250 },
      { month: '1월', value: 280 },
      { month: '2월', value: 305 },
      { month: '3월', value: 350 },
    ],
    merchants: [
      { month: '11월', value: 74 },
      { month: '12월', value: 79 },
      { month: '1월', value: 84 },
      { month: '2월', value: 88 },
      { month: '3월', value: 93 },
    ],
  },
};

type RegionKey = keyof typeof REGION_DATA;
type TabType = 'amount' | 'count' | 'merchants';

const TABS: { label: string; value: TabType }[] = [
  { label: '누적 금액', value: 'amount' },
  { label: '기부 건수', value: 'count' },
  { label: '참여 가맹점', value: 'merchants' },
];

const CHART_TITLE: Record<TabType, string> = {
  amount: '누적 기부 금액 추이 (단위: 만원)',
  count: '누적 기부 건수 추이',
  merchants: '참여 가맹점 추이',
};

const CHART_COLORS: Record<TabType, { stroke: string; fill: string }> = {
  amount: { stroke: '#5f7ef4', fill: 'rgba(95, 126, 244, 0.28)' },
  count: { stroke: '#69bf8c', fill: 'rgba(105, 191, 140, 0.22)' },
  merchants: { stroke: '#e4a35f', fill: 'rgba(228, 163, 95, 0.22)' },
};

export default function OnboardingContent() {
  const [selectedRegion, setSelectedRegion] = useState<RegionKey>('서울특별시');
  const [selectedDistrict, setSelectedDistrict] = useState('강남구');
  const [activeTab, setActiveTab] = useState<TabType>('amount');

  const chartData = useMemo(() => REGION_DATA[selectedRegion][activeTab], [selectedRegion, activeTab]);
  const districts = REGION_DATA[selectedRegion].districts;
  const { stroke, fill } = CHART_COLORS[activeTab];

  const handleRegionChange = (value: RegionKey) => {
    setSelectedRegion(value);
    setSelectedDistrict(REGION_DATA[value].districts[0]);
  };

  return (
    <div className="flex flex-col gap-7">
      <section className="grid grid-cols-3 gap-3">
        {SUMMARY_STATS.map((item) => (
          <Card key={item.label} className="rounded-[24px] px-4 py-6">
            <p style={{ margin: 0, fontSize: '14px', color: 'var(--muted-foreground)' }}>{item.label}</p>
            <p
              style={{
                margin: '18px 0 10px',
                fontSize: '24px',
                lineHeight: 1.1,
                fontWeight: 'var(--weight-bold)',
                color: 'var(--primary)',
                letterSpacing: '-0.03em',
              }}
            >
              {item.value}
            </p>
            <p style={{ margin: 0, fontSize: '14px', color: 'var(--success)', fontWeight: 'var(--weight-semibold)' }}>
              ↑ {item.change}
            </p>
          </Card>
        ))}
      </section>

      <Card className="rounded-[30px] px-5 py-6 sm:px-8 sm:py-8">
        <div className="text-center">
          <h2
            style={{
              margin: 0,
              fontSize: '26px',
              fontWeight: 'var(--weight-bold)',
              letterSpacing: '-0.03em',
              color: 'var(--foreground)',
            }}
          >
            월별 기부 현황
          </h2>
          <p
            style={{
              margin: '18px 0 0',
              color: 'var(--muted-foreground)',
              fontSize: '15px',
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
                  item.tone === 'green'
                    ? 'linear-gradient(180deg, rgba(239, 248, 242, 0.92) 0%, rgba(243, 249, 246, 0.98) 100%)'
                    : item.tone === 'peach'
                      ? 'linear-gradient(180deg, rgba(251, 243, 234, 0.98) 0%, rgba(252, 247, 240, 0.95) 100%)'
                      : item.tone === 'violet'
                        ? 'linear-gradient(180deg, rgba(244, 241, 252, 0.98) 0%, rgba(247, 245, 251, 0.95) 100%)'
                        : 'linear-gradient(180deg, rgba(252, 244, 248, 0.95) 0%, rgba(251, 248, 246, 0.95) 100%)',
              }}
            >
              <div className="mb-5">{item.icon}</div>
              <p style={{ margin: 0, color: 'var(--muted-foreground)', fontSize: '15px' }}>{item.label}</p>
              <p
                style={{
                  margin: '12px 0 0',
                  color: 'var(--foreground)',
                  fontSize: '25px',
                  fontWeight: 'var(--weight-bold)',
                  letterSpacing: '-0.03em',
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
            fontSize: '26px',
            fontWeight: 'var(--weight-bold)',
            letterSpacing: '-0.03em',
            color: 'var(--foreground)',
          }}
        >
          지역별 누적 통계
        </h2>

        <div className="mt-8 space-y-7">
          <div>
            <label
              htmlFor="region-select"
              style={{ display: 'block', marginBottom: 14, fontSize: '15px', color: 'var(--muted-foreground)' }}
            >
              시/도 선택
            </label>
            <select
              id="region-select"
              className="input-base"
              value={selectedRegion}
              onChange={(event) => handleRegionChange(event.target.value as RegionKey)}
              style={{ color: 'var(--foreground)' }}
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
              style={{ display: 'block', marginBottom: 14, fontSize: '15px', color: 'var(--muted-foreground)' }}
            >
              시/군/구 선택
            </label>
            <select
              id="district-select"
              className="input-base"
              value={selectedDistrict}
              onChange={(event) => setSelectedDistrict(event.target.value)}
              style={{ color: 'var(--foreground)' }}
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
          style={{ background: 'var(--input)' }}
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
            margin: '28px 0 16px',
            fontSize: '16px',
            fontWeight: 'var(--weight-bold)',
            color: 'var(--foreground)',
          }}
        >
          {CHART_TITLE[activeTab]}
        </p>

        <div style={{ height: 300 }}>
          <ResponsiveContainer width="100%" height="100%">
            <AreaChart data={chartData} margin={{ top: 8, right: 8, left: -24, bottom: 0 }}>
              <defs>
                <linearGradient id="onboardingAreaFill" x1="0" x2="0" y1="0" y2="1">
                  <stop offset="0%" stopColor={fill.replace('0.28', '0.38').replace('0.22', '0.3')} />
                  <stop offset="100%" stopColor={fill.replace('0.28', '0.1').replace('0.22', '0.08')} />
                </linearGradient>
              </defs>
              <XAxis
                dataKey="month"
                axisLine={false}
                tickLine={false}
                tick={{ fontSize: 12, fill: 'var(--muted-foreground)' }}
              />
              <YAxis hide />
              <Tooltip
                cursor={{ stroke: 'rgba(120, 134, 165, 0.2)', strokeWidth: 1 }}
                contentStyle={{
                  background: 'rgba(255, 255, 255, 0.94)',
                  border: '1px solid var(--border)',
                  borderRadius: 16,
                  boxShadow: '0 10px 20px rgba(31, 36, 51, 0.08)',
                }}
                labelStyle={{ color: 'var(--muted-foreground)' }}
                itemStyle={{ color: 'var(--foreground)', fontWeight: 700 }}
              />
              <Area
                type="monotone"
                dataKey="value"
                stroke={stroke}
                strokeWidth={3}
                fill="url(#onboardingAreaFill)"
              />
            </AreaChart>
          </ResponsiveContainer>
        </div>
      </Card>
    </div>
  );
}
