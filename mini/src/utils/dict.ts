import useDictStore, {type DictOption} from '@/store/modules/dict'
import {useDict as readDict} from '@shared/hooks/useDict'

export function useDict(...types: string[]): Promise<Record<string, DictOption[]>> {
    return readDict<DictOption>(useDictStore(), types)
}
