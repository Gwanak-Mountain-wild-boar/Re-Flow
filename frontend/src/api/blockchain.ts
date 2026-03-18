import axios from 'axios';
import type { BaseResponse } from '@/types/api';
import type {
	EthTransactionReceipt,
	JsonRpcResponse,
	VerifyTransactionRequest,
	VerifyTransactionResponse,
} from '@/types/blockchain';

const blockchainBaseUrl = (() => {
	const rawUrl = (import.meta.env.VITE_BLOCKCHAIN_URL as string | undefined)?.trim();

	if (!rawUrl) {
		return '';
	}

	const withProtocol = /^https?:\/\//i.test(rawUrl) ? rawUrl : `http://${rawUrl}`;
	return withProtocol.replace(/\/+$/, '');
})();

const isValidTxHash = (value: string) => /^0x([A-Fa-f0-9]{64})$/.test(value);

const toNumber = (hexValue?: string) => {
	if (!hexValue) {
		return undefined;
	}

	const parsed = Number.parseInt(hexValue, 16);
	return Number.isNaN(parsed) ? undefined : parsed;
};

export const verifyTransaction = async (payload: VerifyTransactionRequest) => {
	if (!blockchainBaseUrl) {
		throw new Error('VITE_BLOCKCHAIN_URL이 설정되어 있지 않습니다.');
	}

	const txHash = payload.txHash.trim();
	if (!isValidTxHash(txHash)) {
		return {
			isSuccess: false,
			message: '유효한 tx 해시 형식이 아닙니다.',
			data: {
				txHash,
				isValid: false,
				status: 'FAILED',
				message: 'tx 해시는 0x + 64자리 hex 문자열이어야 합니다.',
			},
		} satisfies BaseResponse<VerifyTransactionResponse>;
	}

	const response = await axios.post<JsonRpcResponse<EthTransactionReceipt | null>>(blockchainBaseUrl, {
		jsonrpc: '2.0',
		id: Date.now(),
		method: 'eth_getTransactionReceipt',
		params: [txHash],
	});

	const rpc = response.data;

	if (rpc.error) {
		return {
			isSuccess: false,
			message: rpc.error.message || 'JSON-RPC 요청이 실패했습니다.',
			data: {
				txHash,
				isValid: false,
				status: 'FAILED',
				message: rpc.error.message || 'JSON-RPC 요청이 실패했습니다.',
			},
		};
	}

	if (!rpc.result) {
		return {
			isSuccess: false,
			message: '해당 tx 해시의 영수증을 찾지 못했습니다. (미채굴 또는 잘못된 해시)',
			data: {
				txHash,
				isValid: false,
				status: 'PENDING',
				message: '해당 tx 해시의 영수증을 찾지 못했습니다.',
			},
		};
	}

	const receipt = rpc.result;
	const isSuccessStatus = receipt.status === '0x1';

	return {
		isSuccess: isSuccessStatus,
		message: isSuccessStatus
			? '트랜잭션 검증에 성공했습니다.'
			: '트랜잭션이 실패(리버트) 상태입니다.',
		data: {
			txHash: receipt.transactionHash || txHash,
			isValid: isSuccessStatus,
			status: isSuccessStatus ? 'SUCCESS' : 'FAILED',
			blockNumber: toNumber(receipt.blockNumber),
			blockHash: receipt.blockHash,
			from: receipt.from,
			to: receipt.to ?? undefined,
			message: isSuccessStatus ? '정상 처리된 트랜잭션입니다.' : '실패(리버트)된 트랜잭션입니다.',
		},
	};
};
