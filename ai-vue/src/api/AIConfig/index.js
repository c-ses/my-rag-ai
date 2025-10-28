import axios from '../request.js'

const  configApi = {
    async getConfigList(){
        const res = await axios.get('/api/config')
        return res.data
    },

    async getConfigListEnabled(){
        return await axios.get('/api/config/enabled')

    },

    async insertOrUpdateConfig(data){
        // data.enable = data.enable ? 1 : 0
        return await axios.post('/api/config', data)
    },

    async deleteConfig(data){
        return await axios.delete('/api/config', {
            params: {
                id: data
            }
        })
    },
}

export default configApi
