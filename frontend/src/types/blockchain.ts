export interface VerifyTransactionRequest {
	txHash: string;
}

export interface JsonRpcError {
	code: number;
	message: string;
	data?: unknown;
}

export interface EthTransactionReceipt {
	transactionHash: string;
	blockHash: string;
	blockNumber: string;
	from: string;
	to: string | null;
	status?: string;
}

export interface JsonRpcResponse<T> {
	jsonrpc: string;
	id: number | string | null;
	result?: T;
	error?: JsonRpcError;
}

export interface VerifyTransactionResponse {
	txHash: string;
	isValid: boolean;
	status?: 'SUCCESS' | 'FAILED' | 'PENDING' | string;
	blockNumber?: number;
	blockHash?: string;
	from?: string;
	to?: string;
	amount?: number | string;
	network?: string;
	timestamp?: string;
	message?: string;
}
