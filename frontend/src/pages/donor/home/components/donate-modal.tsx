import { useState } from 'react';
import { X } from 'lucide-react';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import Card from '@/components/card';
import Button from '@/components/button/button';
import { postDonation } from '@/api/donation';
import { getRegionCodeByAddress } from '@/api/region';

// ---------------------------------------------------------------------------
// 지역 데이터 상수 (고정값이므로 mockData.ts가 아닌 이 파일에 선언)
// ---------------------------------------------------------------------------
const SIDO_LIST = [
  '서울특별시',
  '경기도',
  '부산광역시',
  '인천광역시',
  '대구광역시',
  '대전광역시',
  '광주광역시',
  '울산광역시',
  '세종특별자치시',
  '강원도',
  '충청북도',
  '충청남도',
  '전라북도',
  '전라남도',
  '경상북도',
  '경상남도',
  '제주특별자치도',
];

const SIGUNGU_MAP: Record<string, string[]> = {
  서울특별시: [
    '강남구', '강동구', '강북구', '강서구', '관악구', '광진구', '구로구', '금천구',
    '노원구', '도봉구', '동대문구', '동작구', '마포구', '서대문구', '서초구', '성동구',
    '성북구', '송파구', '양천구', '영등포구', '용산구', '은평구', '종로구', '중구', '중랑구',
  ],
  경기도: [
    '수원시', '성남시 분당구', '성남시 수정구', '고양시', '용인시', '부천시', '안산시',
    '안양시', '남양주시', '화성시', '평택시', '의정부시', '파주시', '시흥시', '김포시',
    '광명시', '광주시', '군포시', '하남시', '오산시', '이천시',
  ],
  부산광역시: [
    '강서구', '금정구', '기장군', '남구', '동구', '동래구', '부산진구', '북구',
    '사상구', '사하구', '서구', '수영구', '연제구', '영도구', '중구', '해운대구',
  ],
  인천광역시: ['강화군', '계양구', '남동구', '동구', '미추홀구', '부평구', '서구', '연수구', '옹진군', '중구'],
  대구광역시: ['남구', '달서구', '달성군', '동구', '북구', '서구', '수성구', '중구'],
  대전광역시: ['대덕구', '동구', '서구', '유성구', '중구'],
  광주광역시: ['광산구', '남구', '동구', '북구', '서구'],
  울산광역시: ['남구', '동구', '북구', '울주군', '중구'],
  세종특별자치시: ['세종시'],
  강원도: ['강릉시', '동해시', '삼척시', '속초시', '원주시', '춘천시', '태백시'],
  충청북도: ['청주시', '충주시', '제천시'],
  충청남도: ['천안시', '공주시', '보령시', '아산시', '서산시', '논산시', '계룡시', '당진시'],
  전라북도: ['전주시', '군산시', '익산시', '정읍시', '남원시', '김제시'],
  전라남도: ['목포시', '여수시', '순천시', '나주시', '광양시'],
  경상북도: ['포항시', '경주시', '김천시', '안동시', '구미시', '영주시', '영천시', '상주시', '문경시', '경산시'],
  경상남도: ['창원시', '진주시', '통영시', '사천시', '김해시', '밀양시', '거제시', '양산시'],
  제주특별자치도: ['제주시', '서귀포시'],
};

// ---------------------------------------------------------------------------
// 지역 통계 Mock 데이터 (가이드 지정 3건만 정의, 나머지 지역은 카드 숨김)
// ---------------------------------------------------------------------------
interface RegionStat {
  totalKRW: number;
  merchants: number;
  count: number;
}

const REGION_STATS: Record<string, RegionStat> = {
  '서울특별시 강남구': { totalKRW: 184_500_000, merchants: 214, count: 9_842 },
  '부산광역시 해운대구': { totalKRW: 73_200_000, merchants: 98, count: 3_120 },
  '경기도 성남시 분당구': { totalKRW: 92_600_000, merchants: 133, count: 4_420 },
};

// ---------------------------------------------------------------------------
// Props
// ---------------------------------------------------------------------------
interface DonateModalProps {
  onClose: () => void;
}

// ---------------------------------------------------------------------------
// DonateModal
// ---------------------------------------------------------------------------
export function DonateModal({ onClose }: DonateModalProps) {
  const [selectedSido, setSelectedSido] = useState('');
  const [selectedSigungu, setSelectedSigungu] = useState('');
  const [amountInput, setAmountInput] = useState('');
  const queryClient = useQueryClient();

  // 파생 값
  const region =
    selectedSido && selectedSigungu ? `${selectedSido} ${selectedSigungu}` : '';
  const amountRFL = Number(amountInput.replace(/,/g, '')) || 0;
  const amountKRW = amountRFL * 1000;
  const canDonate = !!region && amountRFL > 0;
  const regionStats = REGION_STATS[region] ?? null;

  // 시/도 변경 시 시/군/구 초기화
  const handleSidoChange = (value: string) => {
    setSelectedSido(value);
    setSelectedSigungu('');
  };

  // 금액 입력 — 숫자만 허용, 천 단위 콤마 자동 적용
  const handleAmountChange = (raw: string) => {
    const digits = raw.replace(/[^0-9]/g, '');
    if (!digits) {
      setAmountInput('');
      return;
    }
    setAmountInput(Number(digits).toLocaleString());
  };

  // 빠른 선택 버튼
  const QUICK_AMOUNTS = [10, 30, 50];

  const handleQuickAmount = (amount: number) => {
    setAmountInput(String(amount));
  };

  const donateMutation = useMutation({
    mutationFn: async () => {
      const { regionCode } = await getRegionCodeByAddress(
        `${selectedSido} ${selectedSigungu}`,
      );
      return postDonation({ regionId: regionCode, amount: amountRFL});
    },
    onSuccess: (data) => {
      queryClient.invalidateQueries({ queryKey: ['walletBalance'] });
      const txHash = data.data?.transactionHash;
      alert(`기부 완료${txHash ? `\ntxHash: ${txHash}` : ''}`);
      onClose();
    },
    onError: (err: unknown) => {
      const msg =
        (err as any)?.response?.data?.message ?? '기부에 실패했습니다. 다시 시도해주세요.';
      alert(msg);
    },
  });

  const handleDonate = () => {
    if (!canDonate) return;
    donateMutation.mutate();
  };

  return (
    <div
      className="fixed inset-0 z-50 flex items-end justify-center bg-black/85"
      onClick={onClose}
    >
      <div
        className="w-full max-w-[430px] max-h-[85vh] overflow-y-auto scrollbar-hide"
        style={{
          background: 'var(--color-background-primary, #ffffff)',
          borderRadius: '20px 20px 0 0',
          paddingBottom: 'env(safe-area-inset-bottom)',
        }}
        onClick={(e) => e.stopPropagation()}
      >
        {/* 핸들 */}
        <div className="flex justify-center pb-2 pt-3">
          <div
            style={{ width: 36, height: 4, borderRadius: 2, background: 'var(--border)' }}
          />
        </div>

        {/* 헤더 */}
        <div
          className="sticky top-0 flex items-center justify-between px-4 py-4"
          style={{ background: 'var(--card)', borderBottom: '1px solid var(--border)' }}
        >
          <span
            style={{
              fontSize: 'var(--font-h3)',
              fontWeight: 'var(--weight-semibold)',
              color: 'var(--foreground)',
            }}
          >
            기부하기
          </span>
          <button type="button" onClick={onClose} aria-label="닫기">
            <X size={20} style={{ color: 'var(--muted-foreground)' }} />
          </button>
        </div>

        {/* 콘텐츠 */}
        <div className="flex flex-col gap-5 p-4">
          {/* ---------------------------------------------------------------- */}
          {/* 지역 선택 섹션                                                    */}
          {/* ---------------------------------------------------------------- */}
          <div className="flex flex-col gap-3">
            <p
              style={{
                fontSize: 'var(--font-body)',
                fontWeight: 'var(--weight-semibold)',
                color: 'var(--foreground)',
              }}
            >
              기부 지역 선택
            </p>

            {/* 시/도 */}
            <select
              className="input-base"
              value={selectedSido}
              onChange={(e) => handleSidoChange(e.target.value)}
              style={{ color: selectedSido ? 'var(--foreground)' : 'var(--input-placeholder)' }}
            >
              <option value="" disabled>
                시/도를 선택하세요
              </option>
              {SIDO_LIST.map((sido) => (
                <option key={sido} value={sido}>
                  {sido}
                </option>
              ))}
            </select>

            {/* 시/군/구 */}
            <select
              className="input-base"
              value={selectedSigungu}
              onChange={(e) => setSelectedSigungu(e.target.value)}
              disabled={!selectedSido}
              style={{
                color: selectedSigungu ? 'var(--foreground)' : 'var(--input-placeholder)',
                opacity: selectedSido ? 1 : 0.5,
              }}
            >
              <option value="" disabled>
                시/군/구를 선택하세요
              </option>
              {(SIGUNGU_MAP[selectedSido] ?? []).map((sigungu) => (
                <option key={sigungu} value={sigungu}>
                  {sigungu}
                </option>
              ))}
            </select>
          </div>

          {/* ---------------------------------------------------------------- */}
          {/* 선택 지역 통계 카드 (지역 선택 + REGION_STATS 존재 시에만 표시) */}
          {/* ---------------------------------------------------------------- */}
          {region && regionStats && (
            <Card>
              <p
                style={{
                  fontSize: 'var(--font-h3)',
                  fontWeight: 'var(--weight-semibold)',
                  color: 'var(--foreground)',
                  marginBottom: 12,
                }}
              >
                {region}
              </p>
              <div className="grid grid-cols-3 gap-2">
                <div className="flex flex-col gap-1">
                  <p style={{ fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)' }}>
                    누적 기부금
                  </p>
                  <p
                    style={{
                      fontSize: 'var(--font-body)',
                      fontWeight: 'var(--weight-semibold)',
                      color: 'var(--foreground)',
                    }}
                  >
                    {(regionStats.totalKRW / 100_000_000).toFixed(1)}억원
                  </p>
                </div>
                <div className="flex flex-col gap-1">
                  <p style={{ fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)' }}>
                    참여 가맹점
                  </p>
                  <p
                    style={{
                      fontSize: 'var(--font-body)',
                      fontWeight: 'var(--weight-semibold)',
                      color: 'var(--foreground)',
                    }}
                  >
                    {regionStats.merchants.toLocaleString()}곳
                  </p>
                </div>
                <div className="flex flex-col gap-1">
                  <p style={{ fontSize: 'var(--font-caption)', color: 'var(--muted-foreground)' }}>
                    기부 횟수
                  </p>
                  <p
                    style={{
                      fontSize: 'var(--font-body)',
                      fontWeight: 'var(--weight-semibold)',
                      color: 'var(--foreground)',
                    }}
                  >
                    {regionStats.count.toLocaleString()}회
                  </p>
                </div>
              </div>
            </Card>
          )}

          {/* ---------------------------------------------------------------- */}
          {/* 금액 입력 섹션                                                    */}
          {/* ---------------------------------------------------------------- */}
          <div className="flex flex-col gap-3">
            <p
              style={{
                fontSize: 'var(--font-body)',
                fontWeight: 'var(--weight-semibold)',
                color: 'var(--foreground)',
              }}
            >
              기부 금액
            </p>

            {/* 금액 입력 필드 */}
            <div className="relative">
              <input
                className="input-base"
                type="text"
                inputMode="numeric"
                placeholder="0"
                value={amountInput}
                onChange={(e) => handleAmountChange(e.target.value)}
                style={{ paddingRight: 40 }}
              />
              <span
                className="absolute right-4 top-1/2 -translate-y-1/2"
                style={{ fontSize: 'var(--font-body)', color: 'var(--muted-foreground)' }}
              >
                RFL
              </span>
            </div>

            {/* 원화 환산 (금액 > 0일 때만 표시) */}
            {amountRFL > 0 && (
              <p style={{ fontSize: 'var(--font-caption)', color: 'var(--primary)' }}>
                → {amountKRW.toLocaleString()}원 기부
              </p>
            )}

            {/* 빠른 선택 버튼 */}
            <div className="grid grid-cols-3 gap-2">
              {QUICK_AMOUNTS.map((amount) => (
                <Button
                  key={amount}
                  variant={amountRFL === amount ? 'primary' : 'ghost'}
                  size="sm"
                  fullWidth
                  onClick={() => handleQuickAmount(amount)}
                >
                  {amount} RFL
                </Button>
              ))}
            </div>
          </div>

          {/* ---------------------------------------------------------------- */}
          {/* 기부하기 버튼                                                     */}
          {/* ---------------------------------------------------------------- */}
          <Button
            variant="primary"
            size="md"
            fullWidth
            disabled={!canDonate || donateMutation.isPending}
            onClick={handleDonate}
          >
            {donateMutation.isPending
              ? '처리 중...'
              : canDonate
                ? `${amountRFL} RFL 기부하기`
                : '지역과 금액을 선택해주세요'}
          </Button>
        </div>
      </div>
    </div>
  );
}
